package org.hr.config;

import org.hr.infrastructure.EntityRepositoryJpaBase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

import java.time.Clock;

/**
 * Spring App Configuration Class.
 * Componentele (@Service, @Repository, @Component) sunt descoperite prin component-scan
 * pornind de la pachetul org.hr (HrApplication). Aici se declara doar beanurile de infrastructura
 * care nu sunt clase proprii adnotate:
 * - Clock: sursa de timp injectabila (CR-07, CR-08, CR-10 depind de "data curenta"; testele pot inlocui beanul);
 * - repositoryBaseClass: clasa de baza comuna a repository-urilor Spring Data JPA (Sprint 3).
 */
@Configuration(proxyBeanMethods = false)
@EnableJpaRepositories(basePackages = "org.hr.infrastructure", repositoryBaseClass = EntityRepositoryJpaBase.class)
public class AppScanConfig {

    @Bean
    public Clock systemClock() {
        return Clock.systemDefaultZone();
    }
}
