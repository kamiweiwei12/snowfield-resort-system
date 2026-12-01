package edu.sysu.snowfield.identity.infrastructure.persistence;

import java.util.List;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** app_user/user_role 的MyBatis映射；SQL全部使用参数绑定。 */
@Mapper
public interface AppUserMapper {

    @Select("""
            SELECT user_id, email, password_hash, display_name, phone, status, created_at, updated_at
            FROM app_user
            WHERE email = #{email}
            """)
    AppUserRecord findByEmail(@Param("email") String email);

    @Select("""
            SELECT user_id, email, password_hash, display_name, phone, status, created_at, updated_at
            FROM app_user
            WHERE user_id = #{userId}
            """)
    AppUserRecord findById(@Param("userId") long userId);

    class NewUserParams {
        public Long userId;
        public String email;
        public String passwordHash;
        public String displayName;
        public String phone;
    }

    @Insert("""
            INSERT INTO app_user (email, password_hash, display_name, phone)
            VALUES (#{email}, #{passwordHash}, #{displayName}, #{phone})
            ON CONFLICT (email) DO NOTHING
            """)
    @Options(useGeneratedKeys = true, keyProperty = "userId", keyColumn = "user_id")
    int insertUser(NewUserParams params);

    @Insert("""
            INSERT INTO user_role (user_id, role_id)
            SELECT #{userId}, role_id FROM role WHERE code = 'CUSTOMER'
            """)
    int grantCustomerRole(@Param("userId") long userId);

    @Select("""
            SELECT r.code
            FROM user_role ur
            JOIN role r ON r.role_id = ur.role_id
            WHERE ur.user_id = #{userId}
            ORDER BY r.code
            """)
    List<String> findRoleCodes(@Param("userId") long userId);

    @Select("SELECT count(*) FROM app_user")
    long countAll();
}
