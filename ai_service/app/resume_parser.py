"""
JobGuard AI - Resume Parser Module
Extracts and normalizes raw text from PDF, DOCX, and plain text resumes.
Handles corrupt, empty, and unsupported file formats with structured error reports.
"""

import io
import os
import re
from typing import Optional, Dict, Any
from pydantic import BaseModel, Field

# PDF support via pypdf
try:
    from pypdf import PdfReader
    PYPDF_AVAILABLE = True
except ImportError:
    PYPDF_AVAILABLE = False

# DOCX support via python-docx
try:
    import docx
    DOCX_AVAILABLE = True
except ImportError:
    DOCX_AVAILABLE = False


class ResumeParseResult(BaseModel):
    success: bool
    filename: str
    file_type: str
    raw_text: str = ""
    character_count: int = 0
    word_count: int = 0
    page_count: int = 1
    error: Optional[str] = None
    warnings: list[str] = Field(default_factory=list)


class ResumeParser:
    """
    Production-grade text extraction from resume documents.
    Enforces size boundaries and format isolation.
    """

    ALLOWED_EXTENSIONS = {".pdf", ".docx", ".txt"}
    MAX_FILE_SIZE_BYTES = 5 * 1024 * 1024  # 5 MB

    @classmethod
    def clean_text(cls, text: str) -> str:
        """Sanitize text: remove null bytes, excessive whitespace, and uniform line breaks."""
        if not text:
            return ""
        # Remove null characters
        cleaned = text.replace("\x00", " ")
        # Replace Windows / old Mac line breaks
        cleaned = cleaned.replace("\r\n", "\n").replace("\r", "\n")
        # Collapse multiple empty lines
        cleaned = re.sub(r"\n{3,}", "\n\n", cleaned)
        # Strip trailing/leading spaces per line
        cleaned = "\n".join(line.strip() for line in cleaned.splitlines())
        return cleaned.strip()

    @classmethod
    def parse_pdf_bytes(cls, content: bytes, filename: str) -> ResumeParseResult:
        if not PYPDF_AVAILABLE:
            return ResumeParseResult(
                success=False,
                filename=filename,
                file_type="pdf",
                error="PDF parsing library (pypdf) is not installed."
            )

        if len(content) == 0:
            return ResumeParseResult(
                success=False,
                filename=filename,
                file_type="pdf",
                error="The uploaded PDF file is empty (0 bytes)."
            )

        try:
            reader = PdfReader(io.BytesIO(content))
            page_count = len(reader.pages)
            if page_count == 0:
                return ResumeParseResult(
                    success=False,
                    filename=filename,
                    file_type="pdf",
                    page_count=0,
                    error="The uploaded PDF contains no pages."
                )

            extracted_pages = []
            warnings = []
            for idx, page in enumerate(reader.pages):
                try:
                    text = page.extract_text() or ""
                    extracted_pages.append(text)
                except Exception as page_err:
                    warnings.append(f"Failed to extract text from page {idx + 1}: {str(page_err)}")

            full_text = cls.clean_text("\n\n".join(extracted_pages))
            if not full_text:
                warnings.append("No text could be extracted. The PDF may be a scanned image or protected.")

            words = len(full_text.split())
            return ResumeParseResult(
                success=True,
                filename=filename,
                file_type="pdf",
                raw_text=full_text,
                character_count=len(full_text),
                word_count=words,
                page_count=page_count,
                warnings=warnings
            )
        except Exception as e:
            return ResumeParseResult(
                success=False,
                filename=filename,
                file_type="pdf",
                error=f"Corrupt or invalid PDF file: {str(e)}"
            )

    @classmethod
    def parse_docx_bytes(cls, content: bytes, filename: str) -> ResumeParseResult:
        if not DOCX_AVAILABLE:
            return ResumeParseResult(
                success=False,
                filename=filename,
                file_type="docx",
                error="DOCX parsing library (python-docx) is not installed."
            )

        if len(content) == 0:
            return ResumeParseResult(
                success=False,
                filename=filename,
                file_type="docx",
                error="The uploaded DOCX file is empty (0 bytes)."
            )

        try:
            doc = docx.Document(io.BytesIO(content))
            paragraphs = [p.text for p in doc.paragraphs if p.text.strip()]

            # Also check text inside tables (resumes frequently use tables for layout)
            table_cells = []
            for table in doc.tables:
                for row in table.rows:
                    for cell in row.cells:
                        text = cell.text.strip()
                        if text and text not in table_cells:
                            table_cells.append(text)

            combined_text = "\n".join(paragraphs + table_cells)
            cleaned = cls.clean_text(combined_text)

            words = len(cleaned.split())
            return ResumeParseResult(
                success=True,
                filename=filename,
                file_type="docx",
                raw_text=cleaned,
                character_count=len(cleaned),
                word_count=words,
                page_count=1
            )
        except Exception as e:
            return ResumeParseResult(
                success=False,
                filename=filename,
                file_type="docx",
                error=f"Corrupt or invalid DOCX document: {str(e)}"
            )

    @classmethod
    def parse_text_bytes(cls, content: bytes, filename: str) -> ResumeParseResult:
        try:
            raw_text = content.decode("utf-8", errors="replace")
            cleaned = cls.clean_text(raw_text)
            words = len(cleaned.split())
            return ResumeParseResult(
                success=True,
                filename=filename,
                file_type="txt",
                raw_text=cleaned,
                character_count=len(cleaned),
                word_count=words,
                page_count=1
            )
        except Exception as e:
            return ResumeParseResult(
                success=False,
                filename=filename,
                file_type="txt",
                error=f"Unable to decode text file: {str(e)}"
            )

    @classmethod
    def parse_file_bytes(cls, content: bytes, filename: str) -> ResumeParseResult:
        """Route parsing based on file extension with size and integrity verification."""
        if len(content) > cls.MAX_FILE_SIZE_BYTES:
            return ResumeParseResult(
                success=False,
                filename=filename,
                file_type="unknown",
                error=f"File exceeds maximum allowed size of {cls.MAX_FILE_SIZE_BYTES // (1024 * 1024)} MB."
            )

        ext = os.path.splitext(filename.lower())[1]
        if ext == ".pdf":
            return cls.parse_pdf_bytes(content, filename)
        elif ext == ".docx":
            return cls.parse_docx_bytes(content, filename)
        elif ext == ".txt":
            return cls.parse_text_bytes(content, filename)
        else:
            return ResumeParseResult(
                success=False,
                filename=filename,
                file_type=ext.lstrip(".") or "unknown",
                error=f"Unsupported file format '{ext}'. Supported formats: .pdf, .docx, .txt"
            )

    @classmethod
    def parse_file_path(cls, file_path: str) -> ResumeParseResult:
        """Read and parse a file from disk."""
        if not os.path.exists(file_path):
            return ResumeParseResult(
                success=False,
                filename=os.path.basename(file_path),
                file_type="unknown",
                error="File does not exist at specified path."
            )

        try:
            with open(file_path, "rb") as f:
                content = f.read()
            return cls.parse_file_bytes(content, os.path.basename(file_path))
        except Exception as e:
            return ResumeParseResult(
                success=False,
                filename=os.path.basename(file_path),
                file_type="unknown",
                error=f"Failed to read file: {str(e)}"
            )
