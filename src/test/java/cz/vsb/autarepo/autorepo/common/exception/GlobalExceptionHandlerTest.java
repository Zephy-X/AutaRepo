package cz.vsb.autarepo.autorepo.common.exception;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.servlet.ModelAndView;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
class GlobalExceptionHandlerTest {

    @Test
    void technicalFailureReturns500AndLogsOperationAndType(CapturedOutput output) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/reservations");
        request.addParameter("userId", "1");

        ModelAndView view = new GlobalExceptionHandler()
                .handleGenericException(new DataAccessResourceFailureException("database down"), request);

        assertThat(view.getViewName()).isEqualTo("error/500");
        assertThat(view.getStatus().value()).isEqualTo(500);
        assertThat(output).contains("ERROR")
                .contains("Request failed: POST /reservations -> HTTP 500 error page")
                .contains("org.springframework.dao.DataAccessResourceFailureException")
                .doesNotContain("userId");
    }
}
