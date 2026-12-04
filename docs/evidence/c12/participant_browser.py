"""C12 participant browser instrument (AI proxy participant).

Drives one persistent headless Chromium window. After every action it prints only what a sighted
user would see: the visible page text and a numbered list of visible links, buttons and form fields.
It never prints HTML source. Every command and every screen is appended to a timestamped log.

    python participant_browser.py start URL     open the browser on URL
    python participant_browser.py look          show the current screen again
    python participant_browser.py goto URL      type a URL into the address bar
    python participant_browser.py click N       click control [N]   (add --confirm to answer OK to a pop-up question)
    python participant_browser.py fill N TEXT   type TEXT into field [N] (date fields: YYYY-MM-DD)
    python participant_browser.py select N TEXT choose option TEXT in drop-down [N]
    python participant_browser.py back          browser Back button
    python participant_browser.py stop          close the browser

Log file: env PB_LOG (default ./browser-log.txt next to this script).
"""
import datetime
import os
import subprocess
import sys
import tempfile
import time

from playwright.sync_api import sync_playwright

PORT = 9333
HERE = os.path.dirname(os.path.abspath(__file__))
LOG = os.environ.get("PB_LOG", os.path.join(HERE, "browser-log.txt"))

CONTROLS_JS = r"""
() => {
  const vis = e => { const r = e.getBoundingClientRect(); const s = getComputedStyle(e);
    return r.width > 0 && r.height > 0 && s.visibility !== 'hidden' && s.display !== 'none'; };
  const els = [...document.querySelectorAll('a[href], button, input:not([type=hidden]), select, textarea')].filter(vis);
  return els.map((e, i) => {
    e.setAttribute('data-pb', i);
    const tag = e.tagName.toLowerCase();
    let kind = tag === 'a' ? 'link' : tag === 'button' ? 'button' : tag === 'select' ? 'drop-down' : (e.type === 'date' ? 'date field' : 'text field');
    if (tag === 'input' && (e.type === 'submit' || e.type === 'button')) kind = 'button';
    let label = (e.innerText || e.value || '').trim();
    if (tag === 'input' || tag === 'select' || tag === 'textarea') {
      label = (e.labels && e.labels[0] && e.labels[0].innerText.trim()) || '';
      for (let box = e.parentElement, n = 0; !label && box && n < 4; box = box.parentElement, n++) {
        const l = box.querySelector('label'); if (l) label = l.innerText.trim();
      }
      if (!label) label = e.placeholder || '';
    }
    let value = '';
    if (tag === 'select') value = 'selected: "' + (e.selectedOptions[0] ? e.selectedOptions[0].text.trim() : '') + '"; options: ' + [...e.options].map(o => '"' + o.text.trim() + '"').join(', ');
    else if (tag === 'input' || tag === 'textarea') value = 'value: "' + e.value + '"';
    const row = e.closest('tr');
    const ctx = row ? ' (in table row: ' + row.innerText.replace(/\s+/g, ' ').trim().slice(0, 110) + ')' : '';
    return '[' + i + '] ' + kind + ' "' + label.replace(/\s+/g, ' ') + '"' + (value ? ' ' + value : '') + ctx;
  });
}
"""


def log(text):
    with open(LOG, "a", encoding="utf-8") as f:
        f.write(text + "\n")


def screen(page):
    page.wait_for_timeout(400)
    out = ["URL: " + page.url, "--- visible page text ---", page.inner_text("body").strip(),
           "--- visible controls ---"] + page.evaluate(CONTROLS_JS)
    return "\n".join(out)


def connect(p):
    browser = p.chromium.connect_over_cdp(f"http://localhost:{PORT}")
    ctx = browser.contexts[0]
    page = ctx.pages[0] if ctx.pages else ctx.new_page()
    return browser, page


def main(argv):
    if not argv:
        print(__doc__)
        return 2
    cmd, args = argv[0], argv[1:]
    confirm = "--confirm" in args
    args = [a for a in args if a != "--confirm"]
    stamp = datetime.datetime.now().strftime("%Y-%m-%d %H:%M:%S")
    log(f"\n===== {stamp}  > {cmd} {' '.join(args)}{' --confirm' if confirm else ''}")
    with sync_playwright() as p:
        if cmd == "start":
            exe = p.chromium.executable_path
            profile = tempfile.mkdtemp(prefix="c12-profile-")
            subprocess.Popen([exe, "--headless=new", f"--remote-debugging-port={PORT}", f"--user-data-dir={profile}",
                              "--window-size=1400,1000", "about:blank"],
                             stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL,
                             creationflags=getattr(subprocess, "DETACHED_PROCESS", 0))
            for _ in range(50):
                try:
                    browser, page = connect(p)
                    break
                except Exception:
                    time.sleep(0.3)
            else:
                print("browser did not start")
                return 1
            page.goto(args[0])
        else:
            browser, page = connect(p)
        dialogs = []

        def on_dialog(d):
            dialogs.append(d.message)
            d.accept() if confirm else d.dismiss()
        page.on("dialog", on_dialog)

        if cmd == "stop":
            page.evaluate("1")
            browser.close()
            subprocess.run(["taskkill", "/F", "/IM", "chrome-headless-shell.exe"], capture_output=True)
            subprocess.run(["powershell", "-NoProfile", "-Command",
                            f"Get-CimInstance Win32_Process | ? {{ $_.CommandLine -like '*remote-debugging-port={PORT}*' }} | % {{ Stop-Process -Id $_.ProcessId -Force }}"],
                           capture_output=True)
            print("browser closed")
            log("browser closed")
            return 0
        page.evaluate(CONTROLS_JS)  # number the controls of the current screen
        if cmd == "goto":
            page.goto(args[0])
        elif cmd == "back":
            page.go_back()
        elif cmd == "click":
            page.click(f"[data-pb='{args[0]}']")
            page.wait_for_load_state("load")
        elif cmd == "fill":
            page.fill(f"[data-pb='{args[0]}']", " ".join(args[1:]))
        elif cmd == "select":
            page.select_option(f"[data-pb='{args[0]}']", label=" ".join(args[1:]))
        elif cmd not in ("look", "start"):
            print("unknown command")
            return 2
        out = screen(page)
        if dialogs:
            out = "".join(f"POP-UP QUESTION: \"{m}\" -> answered {'OK' if confirm else 'Cancel'}\n" for m in dialogs) + out
        print(out)
        log(out)
        browser.close()
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
