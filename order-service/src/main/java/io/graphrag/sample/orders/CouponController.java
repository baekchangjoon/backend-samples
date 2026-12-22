package io.graphrag.sample.orders;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/coupons")
public class CouponController {

    public record RedeemRequest(
            @Pattern(regexp = "[A-Z]{4}-\\d{4}") String couponCode,
            @Min(1) int quantity) {
    }

    @PostMapping
    public String redeem(@Valid @RequestBody RedeemRequest req) {
        if (req.couponCode().startsWith("GOLD")) {
            return "gold-tier:" + req.quantity();
        }
        return "standard";
    }
}
