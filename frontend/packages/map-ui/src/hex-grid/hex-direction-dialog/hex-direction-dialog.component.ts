import { Component } from '@angular/core';
import { MatDialogRef } from '@angular/material/dialog';
import { MatDialogModule } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-hex-direction-dialog',
  templateUrl: './hex-direction-dialog.component.html',
  standalone: true,
  imports: [
    CommonModule,
    MatDialogModule,
    MatButtonModule
  ]
})
export class HexDirectionDialogComponent {
  constructor(public dialogRef: MatDialogRef<HexDirectionDialogComponent>) {}
  
  closeWithDirection(direction: string): void {
    this.dialogRef.close(direction);
  }
}