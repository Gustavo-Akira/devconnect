package br.com.gustavoakira.devconnect.integration.devprofile;

import br.com.gustavoakira.devconnect.adapters.config.JwtProvider;
import br.com.gustavoakira.devconnect.adapters.config.TopicManager;
import br.com.gustavoakira.devconnect.application.domain.User;
import com.fasterxml.jackson.databind.ObjectMapper;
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

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = {"spring.profiles.active=test", "spring.jpa.open-in-view=false"})
@AutoConfigureMockMvc
class DevProfileDiscoveryIntegrationTest {
    private static final String PATH = "/v1/dev-profiles/discovery";
    @Container static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:15");
    @DynamicPropertySource static void properties(DynamicPropertyRegistry registry) {
        registry.add("db.config.url", POSTGRES::getJdbcUrl);
        registry.add("db.config.username", POSTGRES::getUsername);
        registry.add("db.config.password", POSTGRES::getPassword);
    }
    @Autowired private MockMvc mvc;
    @Autowired private JwtProvider jwt;
    @Autowired private ObjectMapper json;
    @Autowired private JdbcTemplate jdbc;
    @MockitoBean private TopicManager topics;

    @Test
    void authenticatedDiscoveryFiltersActiveProfilesWithoutLeakingPrivateFields() throws Exception {
        final Long caller = user("caller", true);
        final Cookie token = new Cookie("jwt", jwt.generateToken(new User(caller, "test", "caller@example.test", true), 60_000));
        final Long first = profile(user("alpha", true), "Discovery Alpha", "City A", "Go", "Java");
        final Long second = profile(user("beta", true), "Discovery Beta", "City A", "Go");
        profile(user("gamma", true), "Discovery Gamma", "City B", "Python");
        profile(user("disabled", false), "Discovery Disabled", "City A", "Go");
        profile(-1L, "Discovery Orphan", "City A", "Go");

        mvc.perform(get(PATH)).andExpect(status().isForbidden());
        mvc.perform(get(PATH).cookie(token).param("name", "discovery")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content[*].name", containsInAnyOrder("Discovery Alpha", "Discovery Beta", "Discovery Gamma")));
        mvc.perform(get(PATH).cookie(token).param("city", "city a")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2)).andExpect(jsonPath("$.content.length()").value(2));
        final String response = mvc.perform(get(PATH).cookie(token).param("stack", "Go", "Java").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2)).andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(first.intValue()))
                .andExpect(jsonPath("$.content[0].stack", containsInAnyOrder("Go", "Java"))).andReturn().getResponse().getContentAsString();
        final Set<String> fields = new HashSet<>();
        json.readTree(response).get("content").get(0).fieldNames().forEachRemaining(fields::add);
        assertEquals(Set.of("id", "name", "bio", "city", "state", "country", "githubLink", "linkedinLink", "stack"), fields);
        assertFalse(response.contains("private-street") || response.contains("09876-543") || response.contains("@example.test"));
        mvc.perform(get(PATH).cookie(token).param("stack", "Go", "Java").param("size", "1").param("number", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].id").value(second.intValue()));
        mvc.perform(get(PATH).cookie(token).param("stack", "Go", "Java").param("size", "1").param("number", "2"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(0));
        mvc.perform(get(PATH).cookie(token).param("name", "beta").param("city", "City A").param("stack", "Go"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get(PATH).cookie(token).param("number", "-1")).andExpect(status().isBadRequest());
        mvc.perform(get(PATH).cookie(token).param("size", "0")).andExpect(status().isBadRequest());
        mvc.perform(get(PATH).cookie(token).param("size", "101")).andExpect(status().isBadRequest());
        mvc.perform(get(PATH).cookie(token).param("number", "2147483647").param("size", "2")).andExpect(status().isBadRequest());
    }

    private Long user(String name, boolean active) {
        return jdbc.queryForObject("insert into users(email,password,is_active) values (?, 'test', ?) returning id", Long.class, name + "@example.test", active);
    }

    private Long profile(Long userId, String name, String city, String... stack) {
        final Long id = jdbc.queryForObject("""
                insert into dev_profile_entity(user_id,name,bio,street,city,state,country,zip_code,github_link,linkedin_link)
                values (?,?,'Backend developer','private-street',?,'SP','BR','09876-543','https://github.com/test','https://linkedin.com/in/test') returning id
                """, Long.class, userId, name, city);
        for (String tech : stack) {
            jdbc.update("insert into dev_profile_techs(dev_profile_id,tech) values (?,?)", id, tech);
        }
        return id;
    }
}
