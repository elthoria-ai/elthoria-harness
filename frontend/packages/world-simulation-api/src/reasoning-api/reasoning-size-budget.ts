export const WORLD_REASONING_MAX_SNAPSHOT_JSON_CHARS = 2 * 1024 * 1024;
export const WORLD_REASONING_MAX_MCP_TEXT_CHARS = 6 * WORLD_REASONING_MAX_SNAPSHOT_JSON_CHARS + 16384;

export function assertReasoningSnapshotBudget(value: unknown): void {
  let remaining = WORLD_REASONING_MAX_SNAPSHOT_JSON_CHARS;
  const consume = (size: number) => {remaining -= size;if (remaining < 0) throw new RangeError('Reasoning snapshot exceeds its JSON budget');};
  const visit = (item: unknown): void => {
    if (item === null) {consume(4);return;}
    if (typeof item === 'string' || typeof item === 'number' || typeof item === 'boolean') {
      consume(JSON.stringify(item).length);return;
    }
    if (Array.isArray(item)) {
      consume(2 + Math.max(0,item.length-1));item.forEach(visit);return;
    }
    if (item && typeof item === 'object') {
      const entries = Object.entries(item);
      consume(2 + Math.max(0,entries.length-1));
      for (const [key, child] of entries) {consume(JSON.stringify(key).length + 1);visit(child);}
      return;
    }
    throw new TypeError('Expected normalized JSON snapshot');
  };
  visit(value);
}
