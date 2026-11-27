"""Klici na druge storitve: User Service (Simeon) in List Service (Jan).

En skupen httpx.Client -> povezave se ponovno uporabijo; kratki timeouti, da ne čakamo,
če druga storitev ne deluje.
"""
import httpx
from fastapi import HTTPException, status

from . import config

http = httpx.Client(timeout=httpx.Timeout(3.0, connect=2.0))
