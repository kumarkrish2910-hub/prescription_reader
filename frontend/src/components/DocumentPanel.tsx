import { useEffect, useRef } from 'react';
import type { FieldOutput } from '../api/types';

interface Props {
  docId: string;
  text: string;
  selectedField: FieldOutput | null;
}

/**
 * Left panel — the raw document text with the selected field's quote highlighted.
 * Clicking into the panel doesn't change selection; selection is driven from FieldsPanel.
 */
export default function DocumentPanel({ docId, text, selectedField }: Props) {
  const activeRef = useRef<HTMLElement | null>(null);

  // Scroll the highlighted quote into view whenever selection changes
  useEffect(() => {
    activeRef.current?.scrollIntoView?.({ behavior: 'smooth', block: 'center' });
  }, [selectedField]);

  const segments = splitWithHighlights(text, selectedField?.provenance ?? []);

  return (
    <section className="doc-panel">
      <div className="doc-panel-header">
        <span>{docId} · document</span>
        <span>{text.length.toLocaleString()} chars</span>
      </div>
      <div className="doc-panel-body">
        {segments.map((seg, i) =>
          seg.highlighted ? (
            <mark
              key={i}
              className="active"
              ref={i === firstHighlightIndex(segments) ? activeRef : undefined}
            >
              {seg.text}
            </mark>
          ) : (
            <span key={i}>{seg.text}</span>
          ),
        )}
      </div>
    </section>
  );
}

// ---------- helpers ----------

interface Segment {
  text: string;
  highlighted: boolean;
}

function splitWithHighlights(
  text: string,
  spans: { start: number; end: number }[],
): Segment[] {
  if (spans.length === 0) return [{ text, highlighted: false }];

  // merge overlaps, sort
  const sorted = [...spans]
    .filter((s) => s.start < s.end && s.end <= text.length)
    .sort((a, b) => a.start - b.start);

  const merged: { start: number; end: number }[] = [];
  for (const s of sorted) {
    const last = merged[merged.length - 1];
    if (last && s.start <= last.end) {
      last.end = Math.max(last.end, s.end);
    } else {
      merged.push({ ...s });
    }
  }

  const out: Segment[] = [];
  let cursor = 0;
  for (const s of merged) {
    if (s.start > cursor) {
      out.push({ text: text.slice(cursor, s.start), highlighted: false });
    }
    out.push({ text: text.slice(s.start, s.end), highlighted: true });
    cursor = s.end;
  }
  if (cursor < text.length) {
    out.push({ text: text.slice(cursor), highlighted: false });
  }
  return out;
}

function firstHighlightIndex(segments: Segment[]): number {
  return segments.findIndex((s) => s.highlighted);
}
