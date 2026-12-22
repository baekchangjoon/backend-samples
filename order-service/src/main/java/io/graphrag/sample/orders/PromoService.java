package io.graphrag.sample.orders;

import org.springframework.stereotype.Service;

@Service
public class PromoService {

    public String classify(Integer score, String tier, String prefix) {
        String suffix = "normal";
        if (score != null && score == 99) {
            suffix = "jackpot";
        }
        if ("vip".equals(tier)) {
            suffix = suffix + "-vip";
        }
        return prefix + ":" + suffix;
    }
}
