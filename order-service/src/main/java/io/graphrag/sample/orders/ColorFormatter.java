package io.graphrag.sample.orders;

import java.text.ParseException;
import java.util.Locale;
import org.springframework.format.Formatter;
import org.springframework.stereotype.Component;

@Component
public class ColorFormatter implements Formatter<Color> {

    private final ColorRepository colors;

    public ColorFormatter(ColorRepository colors) {
        this.colors = colors;
    }

    @Override
    public Color parse(String text, Locale locale) throws ParseException {
        return colors.findByName(text)
                .orElseThrow(() -> new ParseException("Unknown color: " + text, 0));
    }

    @Override
    public String print(Color object, Locale locale) {
        return object.getName();
    }
}
