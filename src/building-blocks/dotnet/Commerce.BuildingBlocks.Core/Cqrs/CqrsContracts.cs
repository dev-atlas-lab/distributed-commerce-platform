namespace Commerce.BuildingBlocks.Core.Cqrs;

/// <summary>
/// Void-equivalent value type for commands that do not return a payload.
/// </summary>
public readonly record struct Unit
{
    public static readonly Unit Value = new();
}

public interface ICommand<out TResult>;

public interface ICommand : ICommand<Unit>;

public interface ICommandHandler<in TCommand, TResult>
    where TCommand : ICommand<TResult>
{
    Task<TResult> HandleAsync(TCommand command, CancellationToken cancellationToken = default);
}

public interface IQuery<out TResult>;

public interface IQueryHandler<in TQuery, TResult>
    where TQuery : IQuery<TResult>
{
    Task<TResult> HandleAsync(TQuery query, CancellationToken cancellationToken = default);
}
