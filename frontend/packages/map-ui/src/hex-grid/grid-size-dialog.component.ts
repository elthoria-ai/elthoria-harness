import { Component } from '@angular/core';
import { MatDialogRef } from '@angular/material/dialog';
import { FormBuilder, FormGroup, Validators, ReactiveFormsModule } from '@angular/forms';
import { MatDialogModule } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-grid-size-dialog',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule
  ],
  template: `
    <h2 mat-dialog-title>Set Grid Size</h2>
    <mat-dialog-content>
      <form [formGroup]="form">
        <mat-form-field>
          <mat-label>Rows</mat-label>
          <input matInput type="number" formControlName="rows" min="1">
        </mat-form-field>
        <mat-form-field>
          <mat-label>Columns</mat-label>
          <input matInput type="number" formControlName="columns" min="1">
        </mat-form-field>
      </form>
    </mat-dialog-content>
    <mat-dialog-actions>
      <button mat-button (click)="cancel()">Cancel</button>
      <button mat-button color="primary" (click)="submit()" [disabled]="!form.valid">Submit</button>
    </mat-dialog-actions>
  `,
  styles: [`
    mat-form-field {
      display: block;
      margin-bottom: 16px;
    }
  `]
})
export class GridSizeDialogComponent {
  form: FormGroup;

  constructor(
    private dialogRef: MatDialogRef<GridSizeDialogComponent>,
    private fb: FormBuilder
  ) {
    this.form = this.fb.group({
      rows: ['', [Validators.required, Validators.min(1)]],
      columns: ['', [Validators.required, Validators.min(1)]]
    });
  }

  cancel(): void {
    this.dialogRef.close();
  }

  submit(): void {
    if (this.form.valid) {
      this.dialogRef.close(this.form.value);
    }
  }
}