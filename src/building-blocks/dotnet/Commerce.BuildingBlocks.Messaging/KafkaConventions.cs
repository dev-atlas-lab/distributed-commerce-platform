using System.Security.Cryptography;
using System.Text;

namespace Commerce.BuildingBlocks.Messaging;

/// <summary>
/// Canonical Kafka &amp; Outbox conventions enforcing <c>CH-04</c> generation-scoped transactional IDs
/// and non-blocking retry/DLQ topic taxonomy (<c>ADR-0003</c>, <c>ADR-0010</c>).
/// </summary>
public static class KafkaConventions
{
    public static string BuildTransactionalId(string serviceName, int shardId, long generation)
    {
        if (string.IsNullOrWhiteSpace(serviceName))
        {
            throw new ArgumentException("Service name must not be empty.", nameof(serviceName));
        }

        if (shardId < 0)
        {
            throw new ArgumentOutOfRangeException(nameof(shardId), "Shard ID must be non-negative.");
        }

        if (generation < 1)
        {
            throw new ArgumentOutOfRangeException(nameof(generation), "Generation must be >= 1.");
        }

        return $"{serviceName.Trim()}-outbox-shard-{shardId}-gen-{generation}";
    }

    public static string BuildRetryTopic(string baseTopic, string consumerGroup)
    {
        ArgumentException.ThrowIfNullOrWhiteSpace(baseTopic);
        ArgumentException.ThrowIfNullOrWhiteSpace(consumerGroup);
        return $"{baseTopic.Trim()}.{consumerGroup.Trim()}.retry.1m";
    }

    public static string BuildDlqTopic(string baseTopic, string consumerGroup)
    {
        ArgumentException.ThrowIfNullOrWhiteSpace(baseTopic);
        ArgumentException.ThrowIfNullOrWhiteSpace(consumerGroup);
        return $"{baseTopic.Trim()}.{consumerGroup.Trim()}.dlq.v1";
    }

    public static int ComputeShardId(string aggregateId, int shardCount = MessagingOptions.DefaultShardCount)
    {
        ArgumentException.ThrowIfNullOrWhiteSpace(aggregateId);
        if (shardCount <= 0)
        {
            throw new ArgumentOutOfRangeException(nameof(shardCount), "Shard count must be positive.");
        }

        var hash = SHA256.HashData(Encoding.UTF8.GetBytes(aggregateId));
        var value = BitConverter.ToUInt32(hash, 0);
        return (int)(value % (uint)shardCount);
    }
}
