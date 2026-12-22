package io.graphrag.sample.orders;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profiles")
public class ProfileController {

    private final UserRepository users;

    public ProfileController(UserRepository users) {
        this.users = users;
    }

    public record ProfileResponse(String id, String name) {
    }

    @GetMapping("/by-name/{name}")
    public List<ProfileResponse> byName(@PathVariable String name) {
        return users.findByName(name).stream()
                .map(u -> new ProfileResponse(u.getId(), u.getName()))
                .toList();
    }
}
