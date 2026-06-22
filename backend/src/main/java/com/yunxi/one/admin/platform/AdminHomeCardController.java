package com.yunxi.one.admin.platform;

import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.common.security.RequireAdmin;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/home-cards")
@RequireAdmin
public class AdminHomeCardController {
    private final HomeCardService homeCardService;

    public AdminHomeCardController(HomeCardService homeCardService) {
        this.homeCardService = homeCardService;
    }

    @GetMapping
    public ApiResponse<List<HomeCardView>> listAll() {
        return ApiResponse.ok(homeCardService.listAll());
    }

    @PostMapping
    public ApiResponse<HomeCardView> create(@Valid @RequestBody SaveHomeCardRequest request) {
        return ApiResponse.ok(homeCardService.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<HomeCardView> update(@PathVariable Long id,
                                            @Valid @RequestBody SaveHomeCardRequest request) {
        return ApiResponse.ok(homeCardService.update(id, request));
    }

    @PutMapping("/{id}/enabled")
    public ApiResponse<Void> updateEnabled(@PathVariable Long id,
                                           @RequestBody SaveHomeCardEnabledRequest request) {
        homeCardService.updateEnabled(id, Boolean.TRUE.equals(request.getEnabled()));
        return ApiResponse.ok();
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        homeCardService.delete(id);
        return ApiResponse.ok();
    }
}
