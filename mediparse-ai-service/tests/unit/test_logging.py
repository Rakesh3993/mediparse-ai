import json
import logging

from app.core.logging import StructuredJsonFormatter, clear_request_context, set_request_context


def test_structured_json_formatter_includes_context_and_redacts_secrets():
    formatter = StructuredJsonFormatter()
    set_request_context(request_id="req-123", job_id="job-456", document_id="doc-789")
    try:
        record = logging.LogRecord(
            name="test.logger",
            level=logging.INFO,
            pathname=__file__,
            lineno=1,
            msg="Test log event",
            args=(),
            exc_info=None,
        )
        record.api_key = "should-not-appear"
        record.processingStage = "health_check"

        formatted = json.loads(formatter.format(record))
        assert formatted["level"] == "INFO"
        assert formatted["message"] == "Test log event"
        assert formatted["requestId"] == "req-123"
        assert formatted["jobId"] == "job-456"
        assert formatted["documentId"] == "doc-789"
        assert formatted["api_key"] == "***REDACTED***"
        assert formatted["processingStage"] == "health_check"
    finally:
        clear_request_context()
