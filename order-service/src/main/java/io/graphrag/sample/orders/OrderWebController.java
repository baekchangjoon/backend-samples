package io.graphrag.sample.orders;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/web/orders")
public class OrderWebController {

    /** 폼 커맨드 객체(JavaBean — form-urlencoded 바인딩). */
    public static class OrderForm {
        private String customer;
        private Integer quantity;

        public String getCustomer() {
            return customer;
        }

        public void setCustomer(String customer) {
            this.customer = customer;
        }

        public Integer getQuantity() {
            return quantity;
        }

        public void setQuantity(Integer quantity) {
            this.quantity = quantity;
        }
    }

    @PostMapping
    public String submit(OrderForm form) {
        if (form.getQuantity() == null || form.getQuantity() < 1 || form.getQuantity() > 100) {
            return "redirect:/web/orders/error";
        }
        return "redirect:/web/orders/ok";
    }
}
