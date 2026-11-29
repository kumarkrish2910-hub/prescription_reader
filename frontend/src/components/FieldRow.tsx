import type { CatalogField, FieldOutput } from '../api/types';
import FieldValue from './FieldValue';

interface Props {
  field: CatalogField;
  output: FieldOutput;
  selected: boolean;
  onSelect: () => void;
}

export default function FieldRow({ field, output, selected, onSelect }: Props) {
  const confidence = output.status === 'extracted' ? output.confidence : undefined;
  const badge =
    output.status !== 'extracted' ? (
      <span className={`status-badge ${output.status}`}>{output.status}</span>
    ) : null;

  return (
    <div
      className={`field-row${selected ? ' selected' : ''}`}
      onClick={onSelect}
      role="button"
      tabIndex={0}
      onKeyDown={(e) => (e.key === 'Enter' || e.key === ' ') && onSelect()}
    >
      <div className="field-label">{field.label}</div>
      <div>
        <FieldValue field={field} output={output} />
        {badge && <div style={{ marginTop: 4 }}>{badge}</div>}
      </div>
      {confidence && <span className={`conf-dot ${confidence}`} title={confidence} />}
    </div>
  );
}
