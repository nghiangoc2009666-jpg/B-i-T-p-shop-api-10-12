package vn.iotstar.controller.web;

import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import vn.iotstar.service.StorageService;

@RestController
@RequiredArgsConstructor
public class ImageController {
    private final StorageService storage;

    @GetMapping("/images/{filename:.+}")
    public ResponseEntity<Resource> image(@PathVariable String filename) {
        return storage.load(filename)
                .map(r -> ResponseEntity.ok()
                        .contentType(MediaTypeFactory.getMediaType(r).orElse(MediaType.APPLICATION_OCTET_STREAM))
                        .body(r))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
