import type { CatalogField, FieldOutput } from '../api/types';

/**
 * Renders the value of one extracted field based on its catalog type.
 * Nothing here is hardcoded to a specific field id.
 */
export default function FieldValue({
  field,
  output,
}: {
  field: CatalogField;
  output: FieldOutput;
}) {
  if (output.status === 'unknown') {
    return <span className="field-value muted">— not stated</span>;
  }
  if (output.status === 'conflict') {
    return (
      <span className="field-value muted">
        ⚠ conflicting values
        {output.note && <span className="chip">{output.note}</span>}
      </span>
    );
  }

  const v = output.value;

  switch (field.type) {
    case 'coded': {
      const opt = field.options?.find((o) => o.code === v);
      return <span className="field-value">{opt?.label ?? String(v)}</span>;
    }
    case 'coded_multi': {
      const list = Array.isArray(v) ? v : [];
      return (
        <span className="field-value">
          {list.map((code, i) => {
            const opt = field.options?.find((o) => o.code === code);
            return (
              <span key={i} className="chip">
                {opt?.label ?? String(code)}
              </span>
            );
          })}
        </span>
      );
    }
    case 'string_list': {
      const list = Array.isArray(v) ? v : [];
      if (list.length === 0) return <span className="field-value muted">(none)</span>;
      return (
        <span className="field-value">
          {list.map((item, i) => (
            <span key={i} className="chip">
              {String(item)}
            </span>
          ))}
        </span>
      );
    }
    case 'date':
      return <span className="field-value">{String(v)}</span>;
    case 'integer':
    case 'number':
      return <span className="field-value">{String(v)}</span>;
    case 'string':
    default:
      return <span className="field-value">{String(v)}</span>;
  }
}
