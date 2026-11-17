package com.xq.knowledge.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.List;

@Component
public class AuthSchemaInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AuthSchemaInitializer.class);

    private final DataSource dataSource;
    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;
    private final TransactionTemplate transactionTemplate;

    public AuthSchemaInitializer(
            DataSource dataSource,
            JdbcTemplate jdbc,
            PasswordEncoder passwordEncoder,
            PlatformTransactionManager transactionManager
    ) {
        this.dataSource = dataSource;
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(connection, new ClassPathResource("db/auth-schema.sql"));
        }
        transactionTemplate.executeWithoutResult(status -> {
            if (count("sys_user") > 0 || count("sys_role") > 0 || count("sys_menu") > 0) {
                return;
            }
            seed();
            log.info("已初始化管理员账号 admin");
        });
    }

    private void seed() {
        jdbc.update("""
                insert into sys_user (user_id, user_name, nick_name, password, status, remark, create_time)
                values (1, 'admin', '管理员', ?, '0', '管理员', now())
                """, passwordEncoder.encode("admin123"));
        jdbc.update("""
                insert into sys_role (role_id, role_name, role_key, role_sort, status, remark, create_time)
                values (1, '管理员', 'admin', 1, '0', '管理员', now())
                """);
        jdbc.update("insert into sys_user_role (user_id, role_id) values (1, 1)");
        for (MenuSeed menu : MENUS) {
            jdbc.update("""
                    insert into sys_menu (menu_id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms)
                    values (?, ?, ?, ?, ?, ?, ?, '0', '0', ?)
                    """, menu.id(), menu.name(), menu.parentId(), menu.orderNum(), menu.path(), menu.component(), menu.type(), menu.perms());
            jdbc.update("insert into sys_role_menu (role_id, menu_id) values (1, ?)", menu.id());
        }
    }

    private int count(String table) {
        Integer count = jdbc.queryForObject("select count(*) from " + table, Integer.class);
        return count == null ? 0 : count;
    }

    private record MenuSeed(
            long id,
            String name,
            long parentId,
            int orderNum,
            String path,
            String component,
            String type,
            String perms
    ) {
    }

    private static final List<MenuSeed> MENUS = List.of(
            new MenuSeed(1, "控制台", 0, 1, "console", "ConsoleView", "C", null),
            new MenuSeed(2, "系统管理", 0, 2, "system", null, "M", null),
            new MenuSeed(3, "用户管理", 2, 1, "user", "UserView", "C", "system:user:list"),
            new MenuSeed(4, "用户新增", 3, 1, "", null, "F", "system:user:add"),
            new MenuSeed(5, "用户修改", 3, 2, "", null, "F", "system:user:edit"),
            new MenuSeed(6, "用户删除", 3, 3, "", null, "F", "system:user:remove"),
            new MenuSeed(7, "重置密码", 3, 4, "", null, "F", "system:user:resetPwd"),
            new MenuSeed(8, "角色管理", 2, 2, "role", "RoleView", "C", "system:role:list"),
            new MenuSeed(9, "角色新增", 8, 1, "", null, "F", "system:role:add"),
            new MenuSeed(10, "角色修改", 8, 2, "", null, "F", "system:role:edit"),
            new MenuSeed(11, "角色删除", 8, 3, "", null, "F", "system:role:remove"),
            new MenuSeed(12, "菜单管理", 2, 3, "menu", "MenuView", "C", "system:menu:list"),
            new MenuSeed(13, "菜单新增", 12, 1, "", null, "F", "system:menu:add"),
            new MenuSeed(14, "菜单修改", 12, 2, "", null, "F", "system:menu:edit"),
            new MenuSeed(15, "菜单删除", 12, 3, "", null, "F", "system:menu:remove")
    );
}
