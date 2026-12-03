package edu.sysu.snowfield.identity.infrastructure.persistence;

import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Component;

import edu.sysu.snowfield.identity.application.IdentityAccountPort;

/** app_user/user_role 的身份用例适配器。 */
@Component
public class IdentityAccountAdapter implements IdentityAccountPort {

    private final AppUserMapper mapper;

    public IdentityAccountAdapter(AppUserMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public Optional<Account> findByEmail(String email) {
        return map(mapper.findByEmail(email));
    }

    @Override
    public Optional<Account> findById(long userId) {
        return map(mapper.findById(userId));
    }

    @Override
    public Optional<Account> createCustomer(String email, String passwordHash, String displayName, String phone) {
        AppUserMapper.NewUserParams params = new AppUserMapper.NewUserParams();
        params.email = email;
        params.passwordHash = passwordHash;
        params.displayName = displayName;
        params.phone = phone;
        if (mapper.insertUser(params) == 0 || params.userId == null) {
            return Optional.empty();
        }
        if (mapper.grantCustomerRole(params.userId) != 1) {
            throw new IllegalStateException("CUSTOMER种子角色不存在");
        }
        return findById(params.userId);
    }

    private Optional<Account> map(AppUserRecord row) {
        if (row == null) {
            return Optional.empty();
        }
        return Optional.of(new Account(row.userId(), row.email(), row.passwordHash(), row.displayName(),
                row.phone(), row.status(), Set.copyOf(mapper.findRoleCodes(row.userId())),
                row.createdAt()));
    }
}
