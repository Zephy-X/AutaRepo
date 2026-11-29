package cz.vsb.autarepo.autorepo.common.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    public ModelAndView handleResourceNotFound(ResourceNotFoundException e) {
        ModelAndView mav = new ModelAndView("error/404");
        mav.addObject("errorMessage", e.getMessage());
        return mav;
    }

    @ExceptionHandler({ConflictOverlapException.class, CancellationWindowClosedException.class, ApprovalWindowExpiredException.class})
    public ModelAndView handleBusinessException(RuntimeException e) {
        ModelAndView mav = new ModelAndView("error/500");
        mav.addObject("errorMessage", e.getMessage());
        return mav;
    }

    /**
     * C10: a technical failure must leave a diagnostic record (time, operation, failure type, outcome).
     * Only the method and path are logged, never form data or headers.
     */
    @ExceptionHandler(Exception.class)
    public ModelAndView handleGenericException(Exception e, HttpServletRequest request) {
        log.error("Request failed: {} {} -> HTTP 500 error page ({})",
                request.getMethod(), request.getRequestURI(), e.getClass().getName(), e);
        ModelAndView mav = new ModelAndView("error/500");
        mav.setStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        mav.addObject("errorMessage", "An unexpected error occurred: " + e.getMessage());
        return mav;
    }
}
