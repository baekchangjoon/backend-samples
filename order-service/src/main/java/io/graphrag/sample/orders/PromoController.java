package io.graphrag.sample.orders;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/promo")
public class PromoController {

    public record PromoRequest(Integer score, String tier, Long bonus, String code) {
    }

    public record PromoResponse(String result) {
    }

    private final PromoService promo;

    public PromoController(PromoService promo) {
        this.promo = promo;
    }

    @PostMapping
    public PromoResponse evaluate(@RequestBody PromoRequest request) {
        String prefix = "base";
        if (request.score() != null && request.score() == 7) {
            prefix = "lucky";
        }
        if (request.score() != null && request.score() * 2 == 84) {
            prefix = "answer";
        }
        if ("gold".equals(request.tier())) {
            prefix = prefix + "-gold";
        }
        if (request.bonus() != null && request.bonus() * 2 == 10000000000L) {
            prefix = prefix + "-whale";
        }
        if (request.code() != null && request.code().length() == 5) {
            prefix = prefix + "-c5";
        }
        return new PromoResponse(promo.classify(request.score(), request.tier(), prefix));
    }
}
