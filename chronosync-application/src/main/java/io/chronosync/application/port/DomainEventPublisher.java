package io.chronosync.application.port;

import io.chronosync.domain.event.DomainEvent;
import java.util.List;

/**
 * Outbound port for publishing domain events out of the application layer.
 *
 * <p>Implementations are provided by the infrastructure layer (e.g. an in-memory bus or
 * a message-broker adapter). The application layer depends only on this interface so that
 * the publishing mechanism remains replaceable without touching use-case logic.
 *
 * <p><b>Design Pattern:</b> Port (Hexagonal Architecture), Observer
 * <p><b>SOLID:</b> Dependency Inversion, Interface Segregation
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public interface DomainEventPublisher {

  /**
   * Publishes a single domain event.
   *
   * @param event the domain event to publish; must not be {@code null}
   */
  void publish(DomainEvent event);

  /**
   * Publishes all events in the provided list in order.
   *
   * <p>Implementations must preserve the list order so that subscribers observe
   * events in the same sequence they were raised by the aggregate.
   *
   * @param events ordered list of domain events to publish; must not be {@code null}
   */
  void publishAll(List<DomainEvent> events);
}
