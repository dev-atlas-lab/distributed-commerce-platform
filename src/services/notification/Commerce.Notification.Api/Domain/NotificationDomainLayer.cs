namespace Commerce.Notification.Domain;

/// <summary>
/// Pure Domain layer for Notification Service (delivery status models, template rules; no tactical DDD ceremony).
/// Must NOT depend on ASP.NET Core, EF Core, Npgsql, SMTP/Mailpit clients, Kafka, or outer layers.
/// </summary>
public static class NotificationDomainLayer;
