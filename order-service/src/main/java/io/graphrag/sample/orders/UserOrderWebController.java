package io.graphrag.sample.orders;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/web/users/{userId}")
public class UserOrderWebController {

    private final UserRepository users;

    public UserOrderWebController(UserRepository users) {
        this.users = users;
    }

    /** 클래스-레벨 {userId}는 여기서만 @PathVariable로 해석된다(핸들러 파라미터엔 없음). */
    @ModelAttribute("user")
    public User findUser(@PathVariable("userId") String userId) {
        return users.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
    }

    /** 폼 커맨드 객체(JavaBean — form-urlencoded 바인딩). */
    public static class OrderForm {
        private Integer amount;

        public Integer getAmount() {
            return amount;
        }

        public void setAmount(Integer amount) {
            this.amount = amount;
        }
    }

    @PostMapping("/submit")
    public String submit(OrderForm form) {
        if (form.getAmount() == null || form.getAmount() < 1 || form.getAmount() > 1000) {
            return "redirect:/web/users/error";
        }
        return "redirect:/web/users/ok";
    }
}
