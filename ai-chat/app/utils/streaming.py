import asyncio
from collections.abc import AsyncGenerator, AsyncIterator
from contextlib import asynccontextmanager
from typing import TypeVar


EventT = TypeVar("EventT")


@asynccontextmanager
async def heartbeat_stream(
    source: AsyncGenerator[EventT, None],
    *,
    heartbeat_seconds: float,
    timeout_seconds: float,
) -> AsyncIterator[AsyncIterator[EventT | None]]:
    """Yield source events and idle heartbeats (None) until the total timeout.

    Catch TimeoutError inside the context to mark business state before cleanup.
    Leaving the context cancels and awaits the pending read, then closes source.
    """
    pending: asyncio.Task[EventT] | None = None
    loop = asyncio.get_running_loop()
    deadline = loop.time() + timeout_seconds

    async def events() -> AsyncIterator[EventT | None]:
        nonlocal pending
        while True:
            if pending is None:
                pending = asyncio.create_task(anext(source))
            remaining = deadline - loop.time()
            if remaining <= 0:
                raise TimeoutError
            done, _ = await asyncio.wait({pending}, timeout=min(heartbeat_seconds, remaining))
            if not done:
                if loop.time() < deadline:
                    yield None
                continue
            completed = pending
            pending = None
            try:
                event = completed.result()
            except StopAsyncIteration:
                return
            yield event

    try:
        yield events()
    finally:
        if pending is not None:
            pending.cancel()
            await asyncio.gather(pending, return_exceptions=True)
        await source.aclose()
