package io.graphrag.sample.orders;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/pricing")
public class PricingController {

    public record QuoteRequest(float base, float surcharge) {
    }

    public record QuoteResponse(String result) {
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public QuoteResponse quote(@RequestBody QuoteRequest req) {
        float combined = req.base() * 2.0f + req.surcharge() * 3.0f;
        if (combined < 99.5f) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "base*2 + surcharge*3 must be at least 99.5");
        }
        if (combined > 100.5f) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "base*2 + surcharge*3 must be at most 100.5");
        }
        return new QuoteResponse("quoted");
    }
}
