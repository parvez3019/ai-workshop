package com.olx.ads.api;

import com.olx.ads.domain.Ad;
import com.olx.ads.service.AdRequest;
import com.olx.ads.service.AdService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/ads")
public class AdController {
    private final AdService service;

    public AdController(AdService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Ad create(@RequestBody AdRequest request) {
        if (request.title() == null || request.category() == null || request.price() == null || request.sellerId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "title, category, price and sellerId are required");
        }
        return service.create(request);
    }

    @GetMapping
    public List<Ad> list() {
        return service.list();
    }

    @GetMapping("/{id:\\d+}")
    public Ad get(@PathVariable long id) {
        return service.get(id);
    }

    @PatchMapping("/{id}")
    public Ad edit(@PathVariable long id, @RequestBody AdRequest changes) {
        return service.edit(id, changes);
    }

    @PostMapping("/{id}/moderate")
    public Ad moderate(@PathVariable long id) {
        return service.moderate(id);
    }

    @PostMapping("/{id}/submit")
    public Ad submit(@PathVariable long id) {
        return service.submit(id);
    }

    @PostMapping("/{id}/approve")
    public Ad approve(@PathVariable long id) {
        return service.approve(id);
    }

    @PostMapping("/{id}/reject")
    public Ad reject(@PathVariable long id, @RequestBody RejectRequest request) {
        return service.reject(id, request.reason());
    }

    @PostMapping("/{id}/renew")
    public Ad renew(@PathVariable long id) {
        return service.renew(id);
    }

    @PostMapping("/{id}/pause")
    public Ad pause(@PathVariable long id) {
        return service.pause(id);
    }

    @PostMapping("/{id}/resume")
    public Ad resume(@PathVariable long id) {
        return service.resume(id);
    }

    @PostMapping("/{id}/sell")
    public Ad sell(@PathVariable long id) {
        return service.sell(id);
    }

    public record RejectRequest(String reason) {
    }
}
