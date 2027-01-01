package com.baiju13.attendx;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RootController {
    @GetMapping(value = "/", produces = MediaType.TEXT_HTML_VALUE)
    public String home() {
        return """
        <h1>AttendX Pro API</h1>
        <p>Backend is running.</p>
        <p><a href="/actuator/health">Health check</a> |
        <a href="https://github.com/baiju13/AttendX_Pro">GitHub</a></p>
        """;
    }
}
