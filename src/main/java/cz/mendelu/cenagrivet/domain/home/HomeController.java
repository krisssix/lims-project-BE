package cz.mendelu.mymendelu.domain.home;

import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@CrossOrigin(origins = "http://localhost:3000")
@RestController
@RequestMapping("/")
public class HomeController {

    @ApiOperation(value = "Index")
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
