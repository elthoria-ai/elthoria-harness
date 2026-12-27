import { Injectable } from '@angular/core';

@Injectable({
  providedIn: 'root'
})
export class BrowserTextFileReaderService {
  readText(file: Blob): Promise<string> {
    return this.read(file, reader => reader.readAsText(file));
  }

  readDataUrl(file: Blob): Promise<string> {
    return this.read(file, reader => reader.readAsDataURL(file));
  }

  private read(file: Blob, start: (reader: FileReader) => void): Promise<string> {
    return new Promise((resolve, reject) => {
      if (typeof FileReader === 'undefined') {
        reject(new Error('File reading is not available in this browser.'));
        return;
      }

      const reader = new FileReader();
      reader.onload = () => resolve(typeof reader.result === 'string' ? reader.result : '');
      reader.onerror = () => reject(reader.error || new Error('Unable to read the selected file.'));
      start(reader);
    });
  }
}
