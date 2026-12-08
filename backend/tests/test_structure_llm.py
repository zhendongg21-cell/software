"""/structure 真 LLM（百炼 qwen-flash / Token Plan qwen3.8-flash）增强 + 降级契约测试。

覆盖：无 Key 走本地、有 Key 真 AI 整理、溯源恒本地（铁律②）、
LLM 失败/坏 JSON 降级、JSON 围栏解析、stored_chunks 抛错 → PARSE。
全部 mock，无真实网络/DB 依赖。
"""
from __future__ import annotations

import json as _json
import os
import sys
import unittest
import uuid
from unittest import mock

HERE = os.path.dirname(os.path.abspath(__file__))
BACKEND = os.path.dirname(HERE)
sys.path.insert(0, BACKEND)
_DATA_DIR = os.path.join(BACKEND, "data")
os.makedirs(_DATA_DIR, exist_ok=True)
os.environ["STUDYFLOW_DB"] = os.path.join(
    _DATA_DIR, f"test-llm-{os.getpid()}-{uuid.uuid4().hex[:8]}.sqlite3")

import rag  # noqa: E402
import server  # noqa: E402

CHUNKS = [
    {"doc_id": "cs_红黑树", "page": 4, "kp_name": "红黑树旋转", "text": "插入新结点染红，分三情况修复。"},
    {"doc_id": "cs_红黑树", "page": 2, "kp_name": "红黑树旋转", "text": "红黑树五条性质。"},
]
SEGS = [{"text": "红黑树插入修复"}]
TPL = {"title": "T", "sections": [{"h": "H", "points": [{"text": "p"}]}]}


class _FakeLLM:
    name = "bailian-qwen-flash"
    ready = True

    def __init__(self, payload):
        self._payload = payload

    def generate(self, prompt, system=""):
        return self._payload


class TestStructureLLM(unittest.TestCase):
    def test_get_llm_no_key(self):
        with mock.patch.dict(os.environ, {}, clear=True):
            self.assertIsNone(rag.get_llm())

    def test_get_llm_with_key(self):
        with mock.patch.dict(os.environ, {"STUDYFLOW_BAILIAN_KEY": "sk-test"}):
            llm = rag.get_llm()
            self.assertIsNotNone(llm)
            self.assertEqual(llm.name, "bailian-qwen-flash")
            self.assertTrue(llm.ready)

    def test_get_llm_tokenplan_key_env(self):
        with mock.patch.dict(os.environ, {"STUDYFLOW_TOKENPLAN_KEY": "sk-sp-test"}):
            llm = rag.get_llm()
            self.assertIsNotNone(llm)
            self.assertIsInstance(llm, rag.TokenPlanLLM)
            self.assertEqual(llm.name, "tokenplan-qwen3.8-flash")
            self.assertTrue(llm.ready)

    def test_get_llm_sk_sp_in_bailian_env(self):
        # 兼容：sk-sp- 误填进旧变量也走 Token Plan 专属端点，且不用于 embedding。
        with mock.patch.dict(os.environ, {"STUDYFLOW_BAILIAN_KEY": "sk-sp-test"}):
            llm = rag.get_llm()
            self.assertIsInstance(llm, rag.TokenPlanLLM)
            self.assertIsInstance(rag.get_embedder(), rag.HashingEmbedder)

    def test_tokenplan_generate_openai_shape(self):
        payload = {"choices": [{"message": {"content": "你好"}}]}
        fake_url = "https://token-plan.mock/v1/chat/completions"
        with mock.patch.object(rag, "TOKENPLAN_LLM_URL", fake_url), \
             mock.patch.object(rag.urllib.request, "urlopen") as urlopen:
            urlopen.return_value.__enter__.return_value.read.return_value = _json.dumps(payload).encode("utf-8")
            llm = rag.TokenPlanLLM(api_key="sk-sp-test")
            out = llm.generate("hi", system="sys")
        self.assertEqual(out, "你好")
        self.assertEqual(llm.last_model, "qwen3.8-flash")
        req = urlopen.call_args[0][0]
        self.assertEqual(req.full_url, fake_url)
        self.assertEqual(req.get_header("Authorization"), "Bearer sk-sp-test")
        body = _json.loads(req.data.decode("utf-8"))
        self.assertEqual(body["model"], "qwen3.8-flash")
        self.assertEqual(body["messages"], [
            {"role": "system", "content": "sys"},
            {"role": "user", "content": "hi"},
        ])

    def test_no_key_local_path(self):
        with mock.patch.object(rag, "get_llm", return_value=None), \
             mock.patch.object(server.store, "stored_chunks", return_value=CHUNKS):
            r = server.build_structure(SEGS, TPL)
        self.assertEqual(r["engine"], "backend-structure")
        self.assertFalse(r["degraded"])
        self.assertIn("P.", r["sections"][0]["points"][0]["src"])

    def test_llm_success_engine_and_local_src(self):
        payload = '{"title":"AI标题","sections":[{"h":"S1","points":[{"text":"要点A"}]}]}'
        with mock.patch.object(rag, "get_llm", return_value=_FakeLLM(payload)), \
             mock.patch.object(server.store, "stored_chunks", return_value=CHUNKS):
            r = server.build_structure(SEGS, TPL)
        self.assertEqual(r["engine"], "bailian-qwen-flash")
        self.assertFalse(r["degraded"])
        self.assertEqual(r["title"], "AI标题")
        self.assertEqual(r["sections"][0]["h"], "S1")
        self.assertEqual(r["sections"][0]["points"][0]["text"], "要点A")
        self.assertIn("P.", r["sections"][0]["points"][0]["src"])

    def test_llm_src_overrides_model_forged_src(self):
        payload = '{"title":"X","sections":[{"h":"S","points":[{"text":"t","src":"模型编造来源"}]}]}'
        with mock.patch.object(rag, "get_llm", return_value=_FakeLLM(payload)), \
             mock.patch.object(server.store, "stored_chunks", return_value=CHUNKS):
            r = server.build_structure(SEGS, TPL)
        src = r["sections"][0]["points"][0]["src"]
        self.assertIn("P.", src)
        self.assertNotEqual(src, "模型编造来源")

    def test_llm_failure_falls_back_local(self):
        with mock.patch.object(rag, "get_llm", return_value=_FakeLLM(None)), \
             mock.patch.object(server.store, "stored_chunks", return_value=CHUNKS):
            r = server.build_structure(SEGS, TPL)
        self.assertEqual(r["engine"], "backend-structure")
        self.assertFalse(r["degraded"])

    def test_llm_bad_json_falls_back_local(self):
        with mock.patch.object(rag, "get_llm", return_value=_FakeLLM("这不是JSON")), \
             mock.patch.object(server.store, "stored_chunks", return_value=CHUNKS):
            r = server.build_structure(SEGS, TPL)
        self.assertEqual(r["engine"], "backend-structure")
        self.assertFalse(r["degraded"])

    def test_llm_json_fence_parsed(self):
        payload = '```json\n{"title":"F","sections":[{"h":"S","points":[{"text":"t"}]}]}\n```'
        with mock.patch.object(rag, "get_llm", return_value=_FakeLLM(payload)), \
             mock.patch.object(server.store, "stored_chunks", return_value=CHUNKS):
            r = server.build_structure(SEGS, TPL)
        self.assertEqual(r["engine"], "bailian-qwen-flash")
        self.assertEqual(r["title"], "F")

    def test_stored_chunks_raises_parse_even_with_llm(self):
        with mock.patch.object(rag, "get_llm", return_value=_FakeLLM('{"sections":[]}')), \
             mock.patch.object(server.store, "stored_chunks", side_effect=RuntimeError("db down")):
            r = server.build_structure(SEGS, TPL)
        self.assertTrue(r["degraded"])
        self.assertEqual(r["reason"], "PARSE")

    def test_empty_material_no_llm_path(self):
        fake = _FakeLLM('{"sections":[{"h":"S","points":[{"text":"t"}]}]}')
        with mock.patch.object(rag, "get_llm", return_value=fake), \
             mock.patch.object(server.store, "stored_chunks", return_value=[]):
            r = server.build_structure([], {})
        self.assertEqual(r["engine"], "backend-structure")
        self.assertFalse(r["degraded"])


if __name__ == "__main__":
    unittest.main()