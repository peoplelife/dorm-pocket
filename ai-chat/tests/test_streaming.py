import asyncio
import unittest

from app.utils.streaming import heartbeat_stream


class HeartbeatStreamTests(unittest.IsolatedAsyncioTestCase):
    async def test_heartbeats_keep_the_same_source_read_and_preserve_events(self):
        resume = asyncio.Event()
        source_reads = []
        closed = []
        first = {"content": "first"}
        second = {"content": "second"}

        async def source():
            try:
                yield first
                source_reads.append("waiting")
                await resume.wait()
                yield second
            finally:
                closed.append(True)

        async with asyncio.timeout(1):
            async with heartbeat_stream(source(), heartbeat_seconds=0.005, timeout_seconds=1) as events:
                self.assertIs(await anext(events), first)
                self.assertIsNone(await anext(events))
                self.assertIsNone(await anext(events))
                self.assertEqual(source_reads, ["waiting"])
                resume.set()
                remaining = [event async for event in events if event is not None]

        self.assertEqual(remaining, [second])
        self.assertEqual(closed, [True])

    async def test_total_timeout_allows_marking_failure_before_source_cancellation(self):
        timed_out = False
        cancellation_states = []
        closed = []
        output = []

        async def source():
            try:
                yield "partial answer"
                await asyncio.Event().wait()
            except asyncio.CancelledError:
                cancellation_states.append(timed_out)
                raise
            finally:
                closed.append(True)

        async with asyncio.timeout(1):
            with self.assertRaises(TimeoutError):
                async with heartbeat_stream(source(), heartbeat_seconds=0.005, timeout_seconds=0.2) as events:
                    try:
                        async for event in events:
                            output.append(event)
                    except TimeoutError:
                        self.assertEqual(cancellation_states, [])
                        timed_out = True
                        raise

        self.assertEqual(output[0], "partial answer")
        self.assertIn(None, output)
        self.assertEqual(cancellation_states, [True])
        self.assertEqual(closed, [True])

    async def test_closing_consumer_cancels_and_awaits_pending_source_read(self):
        cancelled = []
        closed = []

        async def source():
            try:
                await asyncio.Event().wait()
                yield "unreachable"
            except asyncio.CancelledError:
                cancelled.append(True)
                raise
            finally:
                await asyncio.sleep(0)
                closed.append(True)

        async def consume():
            async with heartbeat_stream(source(), heartbeat_seconds=0.005, timeout_seconds=1) as events:
                async for event in events:
                    yield event

        async with asyncio.timeout(1):
            consumer = consume()
            self.assertIsNone(await anext(consumer))
            await consumer.aclose()

        self.assertEqual(cancelled, [True])
        self.assertEqual(closed, [True])

    async def test_cancelling_consumer_closes_pending_source(self):
        started = asyncio.Event()
        closed = []

        async def source():
            try:
                started.set()
                await asyncio.Event().wait()
                yield "unreachable"
            finally:
                closed.append(True)

        async def consume():
            async with heartbeat_stream(source(), heartbeat_seconds=1, timeout_seconds=2) as events:
                async for _ in events:
                    pass

        async with asyncio.timeout(1):
            consumer = asyncio.create_task(consume())
            await started.wait()
            consumer.cancel()
            with self.assertRaises(asyncio.CancelledError):
                await consumer

        self.assertEqual(closed, [True])

    async def test_leaving_context_after_an_event_closes_suspended_source(self):
        closed = []

        async def source():
            try:
                yield "result"
                await asyncio.Event().wait()
            finally:
                closed.append(True)

        async with heartbeat_stream(source(), heartbeat_seconds=1, timeout_seconds=2) as events:
            self.assertEqual(await anext(events), "result")

        self.assertEqual(closed, [True])

    async def test_source_failure_propagates_without_conversion(self):
        failure = ValueError("source failed")

        async def source():
            yield "partial"
            raise failure

        with self.assertRaises(ValueError) as caught:
            async with heartbeat_stream(source(), heartbeat_seconds=1, timeout_seconds=2) as events:
                self.assertEqual(await anext(events), "partial")
                await anext(events)

        self.assertIs(caught.exception, failure)
