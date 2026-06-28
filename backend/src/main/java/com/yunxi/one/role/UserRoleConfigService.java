package com.yunxi.one.role;

import com.yunxi.one.role.domain.UserRoleConfig;
import org.springframework.stereotype.Service;

@Service
public class UserRoleConfigService {

    private final UserRoleConfigRepository repository;

    public UserRoleConfigService(UserRoleConfigRepository repository) {
        this.repository = repository;
    }

    public UserRoleConfig getCustomConfig(Long userId, Long roleId) {
        return repository.findByUserIdAndRoleId(userId, roleId).orElse(null);
    }

    public void saveCustomConfig(Long userId, Long roleId, String customSystemPrompt, String customCharacterConfig) {
        repository.save(userId, roleId, customSystemPrompt, customCharacterConfig);
    }

    public void deleteCustomConfig(Long userId, Long roleId) {
        repository.deleteByUserIdAndRoleId(userId, roleId);
    }
}
