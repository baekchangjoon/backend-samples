package io.graphrag.sample.orders;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/web/multi")
public class MultiCommandWebController {

    public static class HelperForm {
        private String note;

        public String getNote() {
            return note;
        }

        public void setNote(String note) {
            this.note = note;
        }
    }

    public static class CmdForm {
        @Min(1)
        private Integer amount;

        public Integer getAmount() {
            return amount;
        }

        public void setAmount(Integer amount) {
            this.amount = amount;
        }
    }

    @PostMapping
    public String submit(@ModelAttribute("helper") HelperForm helper,
                         @Valid @ModelAttribute("cmd") CmdForm cmd,
                         BindingResult bindingResult) {
        if (bindingResult.hasErrors() || cmd.getAmount() == null || cmd.getAmount() < 1) {
            return "redirect:/web/multi/error";
        }
        return "redirect:/web/multi/ok";
    }
}
