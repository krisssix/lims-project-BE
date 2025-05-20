package cz.mendelu.cenagrivet.domain.home;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@CrossOrigin(origins = "http://localhost:3000")
@RestController
@RequestMapping("/")
public class HomeController {

    @GetMapping(value = "/", produces = MediaType.TEXT_HTML_VALUE)
    @ResponseStatus(HttpStatus.OK)
    @ResponseBody
    public String index() {
        return (
            "<h1>Cenagrivet Backend</h1>" +
            "<p>v0.0.2</p>" +
            "<p>See <a href=/docs>API docs</a>.</p>"
        );
    }

}
