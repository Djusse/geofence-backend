package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.IndividualSubscription;
import com.yowyob.geofence.domain.model.Subscription;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.out.SubscriptionPersistencePort;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class V1ChiffreAffairesServiceTest {

    private SubscriptionPersistencePort subscription_persistence_port;
    private UserPersistencePort user_persistence_port;
    private V1ChiffreAffairesService v1_chiffre_affaires_service;

    @BeforeEach
    void setUp() {
        subscription_persistence_port = mock(SubscriptionPersistencePort.class);
        user_persistence_port = mock(UserPersistencePort.class);
        v1_chiffre_affaires_service = new V1ChiffreAffairesService(
                subscription_persistence_port,
                user_persistence_port
        );
    }

    @Test
    void computeRevenue_sumsActiveSubscriptionPricesAndBuildsHistory() {
        UUID user_id = UUID.randomUUID();
        Instant now = Instant.now();
        when(user_persistence_port.findAllByRole(UserRole.SUPER_ADMIN)).thenReturn(List.of());
        when(subscription_persistence_port.findAllOrderByCreatedAtAsc()).thenReturn(List.of(
                subscription(user_id, "Business", "9.99", now.minusSeconds(86400 * 60)),
                subscription(user_id, "Premium", "29.99", now.minusSeconds(86400 * 10))
        ));

        var revenue = v1_chiffre_affaires_service.computeRevenue();

        assertThat(revenue.mrr()).isEqualByComparingTo("29.99");
        assertThat(revenue.arr()).isEqualByComparingTo("359.88");
        assertThat(revenue.devise()).isEqualTo("EUR");
        assertThat(revenue.evolution12Mois()).hasSize(12);
        assertThat(revenue.evolution12Mois().get(11).ca()).isEqualByComparingTo("29.99");
        assertThat(revenue.repartitionParPlan()).hasSize(1);
        assertThat(revenue.repartitionParPlan().get(0).plan()).isEqualTo("Premium");
        assertThat(revenue.repartitionParPlan().get(0).abonnementsActifs()).isEqualTo(1);
        assertThat(revenue.repartitionParPlan().get(0).montantMensuel()).isEqualByComparingTo("29.99");
    }

    @Test
    void computeRevenue_reflectsHistoricalPlanBeforeUpgrade() {
        UUID user_id = UUID.randomUUID();
        YearMonth current = YearMonth.now(ZoneOffset.UTC);
        YearMonth previous = current.minusMonths(1);
        Instant business_start = previous.atDay(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant premium_start = current.atDay(1).atStartOfDay().toInstant(ZoneOffset.UTC);

        when(user_persistence_port.findAllByRole(UserRole.SUPER_ADMIN)).thenReturn(List.of());
        when(subscription_persistence_port.findAllOrderByCreatedAtAsc()).thenReturn(List.of(
                subscription(user_id, "Business", "9.99", business_start),
                subscription(user_id, "Premium", "29.99", premium_start)
        ));

        var revenue = v1_chiffre_affaires_service.computeRevenue();
        BigDecimal previous_month_ca = revenue.evolution12Mois().get(revenue.evolution12Mois().size() - 2).ca();

        assertThat(previous_month_ca).isEqualByComparingTo("9.99");
        assertThat(revenue.mrr()).isEqualByComparingTo("29.99");
    }

    @Test
    void computeRevenue_neverMixesCurrencies() {
        Instant start = Instant.now().minusSeconds(86400L * 10);
        when(user_persistence_port.findAllByRole(UserRole.SUPER_ADMIN)).thenReturn(List.of());
        when(subscription_persistence_port.findAllOrderByCreatedAtAsc()).thenReturn(List.of(
                priced("Business", "5000", "XAF", start),
                priced("Business", "5000", "FCFA", start),
                priced("Pro", "20", "USD", start)
        ));

        var revenue = v1_chiffre_affaires_service.computeRevenue();

        assertThat(revenue.parDevise()).extracting("devise").containsExactly("FCFA", "USD");
        assertThat(revenue.parDevise().get(0).mrr()).isEqualByComparingTo("10000");
        assertThat(revenue.parDevise().get(1).mrr()).isEqualByComparingTo("20");
        assertThat(revenue.parDevise().get(1).repartitionParPlan()).hasSize(1);
    }

    @Test
    void computeRevenue_movesAUserToTheNewCurrencyWhenThePlanChanges() {
        UUID user_id = UUID.randomUUID();
        Instant now = Instant.now();
        Subscription euros = subscription(user_id, "Business", "10", now.minusSeconds(86400L * 70));
        euros.updateCurrency("EUR");
        Subscription francs = subscription(user_id, "Local", "5000", now.minusSeconds(3600));
        francs.updateCurrency("FCFA");
        when(user_persistence_port.findAllByRole(UserRole.SUPER_ADMIN)).thenReturn(List.of());
        when(subscription_persistence_port.findAllOrderByCreatedAtAsc()).thenReturn(List.of(euros, francs));

        var tranches = v1_chiffre_affaires_service.computeRevenue().parDevise();

        assertThat(tranches).extracting("devise").containsExactly("FCFA", "EUR");
        assertThat(tranches.get(0).mrr()).isEqualByComparingTo("5000");
        assertThat(tranches.get(1).mrr()).isEqualByComparingTo("0");
        assertThat(tranches.get(1).evolution12Mois().get(10).ca()).isEqualByComparingTo("10");
    }

    private static Subscription priced(String name, String price, String currency, Instant created_at) {
        Subscription subscription = subscription(UUID.randomUUID(), name, price, created_at);
        subscription.updateCurrency(currency);
        return subscription;
    }

    private static Subscription subscription(
            UUID user_id,
            String name,
            String price,
            Instant created_at
    ) {
        return new IndividualSubscription(
                UUID.randomUUID(),
                user_id,
                name,
                new BigDecimal(price),
                true,
                created_at.plusSeconds(86400L * 365),
                created_at,
                created_at,
                10,
                null
        );
    }
}
