/**
 * Deterministic command result shared by player hosts and integrations.
 */
export interface SimCommandResult {
  command: string;
  title: string;
  lines: string[];
  chips: string[];
  error: boolean;
  /** Pre-rendered plain-text fallback (title + lines + chips). */
  text: string;
}

/** Catalog entry powering chat autocomplete and /help. */
export interface SimCommandSpec {
  name: string;
  usage: string;
  description: string;
  argOptions: string[];
}
