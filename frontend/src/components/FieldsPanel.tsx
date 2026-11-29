import type { Catalog, Case } from '../api/types';
import FieldRow from './FieldRow';

interface Props {
  catalog: Catalog;
  activeCase: Case;
  selectedFieldId: string | null;
  onSelect: (fieldId: string) => void;
  caseTabs?: React.ReactNode;
}

/** Groups fields by section (from catalog). */
export default function FieldsPanel({
  catalog,
  activeCase,
  selectedFieldId,
  onSelect,
  caseTabs,
}: Props) {
  return (
    <section className="fields-panel">
      <div className="fields-panel-header">
        <strong>{activeCase.label}</strong>
        {caseTabs}
      </div>
      <div className="fields-panel-body">
        {catalog.sections.map((section) => {
          const fields = catalog.fields.filter((f) => f.section === section.id);
          if (fields.length === 0) return null;
          return (
            <div key={section.id} className="section-group">
              <div className="section-group-title">{section.label}</div>
              {fields.map((f) => {
                const output =
                  activeCase.fields[f.id] ?? { status: 'unknown' as const };
                return (
                  <FieldRow
                    key={f.id}
                    field={f}
                    output={output}
                    selected={selectedFieldId === f.id}
                    onSelect={() => onSelect(f.id)}
                  />
                );
              })}
            </div>
          );
        })}
      </div>
    </section>
  );
}
