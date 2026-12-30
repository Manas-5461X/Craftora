package edu.sst.independentmakersmarketplace.exception;

import static org.hamcrest.Matchers.anEmptyMap;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import edu.sst.independentmakersmarketplace.controller.ProductController;
import edu.sst.independentmakersmarketplace.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class GlobalExceptionHandlerTest {

    @Test
    void unexpectedFailureReturnsSafe500Response() throws Exception {
        var service = mock(ProductService.class);
        when(service.findById(1L)).thenThrow(new IllegalStateException("internal detail"));
        var mvc = MockMvcBuilders.standaloneSetup(new ProductController(service))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

        mvc.perform(get("/api/listings/1"))
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.status").value(500))
            .andExpect(jsonPath("$.message").value("Internal server error"))
            .andExpect(jsonPath("$.path").value("/api/listings/1"))
            .andExpect(jsonPath("$.errors", anEmptyMap()));
    }
}
