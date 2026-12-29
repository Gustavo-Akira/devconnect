package br.com.gustavoakira.devconnect.integration.devprofile;

import br.com.gustavoakira.devconnect.adapters.config.JwtProvider;
import br.com.gustavoakira.devconnect.adapters.config.TopicManager;
import br.com.gustavoakira.devconnect.application.domain.User;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Testcontainers
@SpringBootTest(properties = {"spring.profiles.active=test", "spring.jpa.open-in-view=false"})
@AutoConfigureMockMvc
class SelfProfileIdentityIntegrationTest {
    private static final String PATH = "/v1/dev-profiles/profile";
    @Container static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:15");
    @DynamicPropertySource static void properties(DynamicPropertyRegistry registry) {
        registry.add("db.config.url", POSTGRES::getJdbcUrl);
        registry.add("db.config.username", POSTGRES::getUsername);
        registry.add("db.config.password", POSTGRES::getPassword);
    }
    @Autowired private MockMvc mvc;
    @Autowired private JwtProvider jwt;
    @Autowired private JdbcTemplate jdbc;
    @MockitoBean private TopicManager topics;

    @Test
    void selfProfileResolvesTheAccountLinkAndFailsClosedWhenNotUnique() throws Exception {
        user(7001L, "caller", true);
        user(7002L, "other", true);
        user(7003L, "missing", true);
        user(7004L, "ambiguous", true);
        user(7005L, "disabled", false);
        profile(7001L, 7002L, "Other Person");
        profile(8001L, 7001L, "Caller Profile");
        profile(7003L, 7004L, "First Ambiguous");
        profile(8004L, 7004L, "Second Ambiguous");
        profile(8005L, 7005L, "Disabled Profile");
        jdbc.update("insert into dev_profile_techs(dev_profile_id,tech) values (8001,'Go')");

        mvc.perform(get(PATH).cookie(token(7001L, "caller")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(8001))
                .andExpect(jsonPath("$.name").value("Caller Profile"))
                .andExpect(jsonPath("$.email").value("caller@example.test"))
                .andExpect(jsonPath("$.stack[0]").value("Go"));
        mvc.perform(get(PATH).cookie(token(7002L, "other")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(7001));
        mvc.perform(get(PATH).cookie(token(7003L, "missing")))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.id").doesNotExist());
        mvc.perform(get(PATH).cookie(token(7004L, "ambiguous")))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.id").doesNotExist());
        mvc.perform(get(PATH).cookie(token(7005L, "disabled")))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.id").doesNotExist());
        mvc.perform(get(PATH)).andExpect(status().isForbidden());
    }

    private Cookie token(Long id, String name) throws Exception {
        return new Cookie("jwt", jwt.generateToken(new User(id, "test", name + "@example.test", true), 60_000));
    }

    private void user(Long id, String name, boolean active) {
        jdbc.update("insert into users(id,email,password,is_active) values (?,?,'test',?)", id, name + "@example.test", active);
    }

    private void profile(Long id, Long userId, String name) {
        jdbc.update("""
                insert into dev_profile_entity(id,user_id,name,bio,street,city,state,country,zip_code,github_link,linkedin_link)
                values (?,?,?,'Backend developer','private-street','City A','SP','BR','09876-543','https://github.com/test','https://linkedin.com/in/test')
                """, id, userId, name);
    }
}
