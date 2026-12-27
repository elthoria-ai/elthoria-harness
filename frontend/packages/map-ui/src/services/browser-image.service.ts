import { Inject, Injectable } from '@angular/core';
import { DOCUMENT } from '@angular/common';

export interface ImageDimensions {
  width: number;
  height: number;
}

/**
 * Browser image/media processing port.
 *
 * Image decoding and canvas work stay behind this adapter so upload flows,
 * previews, and other media tools can share the same host boundary in browser,
 * SSR, and test environments.
 */
@Injectable({
  providedIn: 'root'
})
export class BrowserImageService {
  constructor(@Inject(DOCUMENT) private readonly document: Document) {}

  loadImage(dataUrl: string): Promise<HTMLImageElement> {
    return new Promise((resolve, reject) => {
      const image = this.document.createElement('img');
      image.onload = () => resolve(image);
      image.onerror = () => reject(new Error('Failed to load image'));
      image.src = dataUrl;
    });
  }

  async getImageDimensions(dataUrl: string): Promise<ImageDimensions> {
    const image = await this.loadImage(dataUrl);
    return { width: image.width, height: image.height };
  }

  async createThumbnail(dataUrl: string, maxSize = 200): Promise<string> {
    const image = await this.loadImage(dataUrl);
    const dimensions = this.scaleDimensions({ width: image.width, height: image.height }, maxSize);
    const canvas = this.document.createElement('canvas');
    canvas.width = dimensions.width;
    canvas.height = dimensions.height;

    const context = canvas.getContext('2d');
    if (!context) {
      throw new Error('Failed to get canvas context');
    }

    context.drawImage(image, 0, 0, dimensions.width, dimensions.height);
    return canvas.toDataURL('image/png');
  }

  async resizeToBlob(dataUrl: string, maxDimension: number, mimeType = 'image/png'): Promise<Blob> {
    const image = await this.loadImage(dataUrl);
    const dimensions = this.scaleDimensions({ width: image.width, height: image.height }, maxDimension);
    const canvas = this.document.createElement('canvas');
    canvas.width = dimensions.width;
    canvas.height = dimensions.height;

    const context = canvas.getContext('2d', { alpha: mimeType === 'image/png' });
    if (!context) {
      throw new Error('Failed to get canvas context');
    }

    context.clearRect(0, 0, dimensions.width, dimensions.height);
    context.imageSmoothingEnabled = true;
    context.imageSmoothingQuality = 'high';
    context.drawImage(image, 0, 0, dimensions.width, dimensions.height);

    return new Promise((resolve, reject) => {
      canvas.toBlob(blob => {
        if (blob) {
          resolve(blob);
        } else {
          reject(new Error('Failed to convert image'));
        }
      }, mimeType);
    });
  }

  supportsFormat(mimeType: string): boolean {
    const canvas = this.document.createElement('canvas');
    const context = canvas.getContext('2d');
    if (!context) {
      return false;
    }

    canvas.width = 1;
    canvas.height = 1;
    return canvas.toDataURL(mimeType).indexOf(`data:${mimeType}`) === 0;
  }

  scaleDimensions(dimensions: ImageDimensions, maxSize: number): ImageDimensions {
    let { width, height } = dimensions;
    if (width <= 0 || height <= 0 || maxSize <= 0) {
      return { width, height };
    }

    if (width > height && width > maxSize) {
      height = Math.round((height * maxSize) / width);
      width = maxSize;
    } else if (height >= width && height > maxSize) {
      width = Math.round((width * maxSize) / height);
      height = maxSize;
    }

    return { width, height };
  }
}
