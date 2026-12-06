"""Pure Domain layer for AI Worker (assistant policies, safety guardrails, pure domain rules; no tactical DDD).

Must NOT depend on FastAPI, SQLAlchemy, HTTP clients, LLM vendor SDKs, or outer layers.
"""
