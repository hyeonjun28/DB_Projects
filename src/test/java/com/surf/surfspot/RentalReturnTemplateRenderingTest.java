package com.surf.surfspot;

import org.junit.jupiter.api.Test;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.StringTemplateResolver;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RentalReturnTemplateRenderingTest {

    private static final String RETURN_HOURS_EXPRESSION =
            "<dd th:text=\"${returnResult.hours} + '시간'\">3시간</dd>";

    private final TemplateEngine templateEngine = createTemplateEngine();

    @Test
    void missingHoursValueFailsTheReturnResultExpression() {
        Context context = new Context();
        context.setVariable("returnResult", Map.of(
                "rentalId", 2L,
                "equipName", "테스트 장비",
                "fee", BigDecimal.valueOf(10_000)
        ));

        assertThatThrownBy(() -> templateEngine.process(RETURN_HOURS_EXPRESSION, context))
                .hasMessageContaining("hours");
    }

    @Test
    void billedHoursValueRendersInTheReturnResultExpression() {
        Context context = new Context();
        context.setVariable("returnResult", Map.of(
                "rentalId", 2L,
                "equipName", "테스트 장비",
                "hours", 2,
                "fee", BigDecimal.valueOf(10_000)
        ));

        String rendered = templateEngine.process(RETURN_HOURS_EXPRESSION, context);

        assertThat(rendered).contains("2시간");
    }

    private static TemplateEngine createTemplateEngine() {
        SpringTemplateEngine engine = new SpringTemplateEngine();
        engine.setTemplateResolver(new StringTemplateResolver());
        return engine;
    }
}
