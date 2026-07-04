import * as React from 'react';
import { createRoot, type Root } from 'react-dom/client';
import { RemarMarkdown } from 'remar-stream';

export interface RemarRenderOptions {
  content: string;
  isStreaming?: boolean;
  theme?: 'light' | 'dark';
}

export interface RemarRendererHandle {
  render(options: RemarRenderOptions): void;
  unmount(): void;
}

export function createRemarRenderer(container: HTMLElement): RemarRendererHandle {
  const root: Root = createRoot(container);

  return {
    render(options) {
      root.render(
        React.createElement(RemarMarkdown, {
          content: options.content,
          isStreaming: Boolean(options.isStreaming),
          theme: options.theme || 'light',
          className: 'yunxi-remar-markdown'
        })
      );
    },
    unmount() {
      root.unmount();
    }
  };
}
