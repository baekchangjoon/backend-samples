package io.graphrag.sample.orders;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.beans.PropertyEditorSupport;

@Controller
@RequestMapping("/web/editor")
public class EditorFormController {

    private final SkuRecordRepository skus;

    public EditorFormController(SkuRecordRepository skus) {
        this.skus = skus;
    }

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(Sku.class, new SkuEditor(skus));
    }

    public static class EditorForm {
        private Sku sku;
        private Integer quantity;

        public Sku getSku() {
            return sku;
        }

        public void setSku(Sku sku) {
            this.sku = sku;
        }

        public Integer getQuantity() {
            return quantity;
        }

        public void setQuantity(Integer quantity) {
            this.quantity = quantity;
        }
    }

    @PostMapping
    public String submit(EditorForm form) {
        if (form.getSku() == null
                || form.getQuantity() == null || form.getQuantity() < 1 || form.getQuantity() > 100) {
            return "redirect:/web/editor/error";
        }
        return "redirect:/web/editor/ok";
    }

    /** code 토큰 → sku 테이블 조회 → Sku. 미존재 토큰은 바인딩 실패(IllegalArgumentException). */
    private static final class SkuEditor extends PropertyEditorSupport {
        private final SkuRecordRepository skus;

        private SkuEditor(SkuRecordRepository skus) {
            this.skus = skus;
        }

        @Override
        public void setAsText(String text) {
            SkuRecord record = skus.findById(text)
                    .orElseThrow(() -> new IllegalArgumentException("Unknown sku: " + text));
            setValue(new Sku(record.getCode()));
        }
    }
}
