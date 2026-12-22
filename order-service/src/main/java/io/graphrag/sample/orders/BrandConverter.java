package io.graphrag.sample.orders;

import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

@Component
public class BrandConverter implements Converter<String, Brand> {

    private final BrandRepository brands;

    public BrandConverter(BrandRepository brands) {
        this.brands = brands;
    }

    @Override
    public Brand convert(String source) {
        try {
            return brands.findById(Long.parseLong(source.trim())).orElse(null);
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
