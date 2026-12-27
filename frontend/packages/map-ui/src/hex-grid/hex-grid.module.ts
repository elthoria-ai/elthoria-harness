import { NgModule } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule, ReactiveFormsModule } from '@angular/forms';

// Components
import { HexGridComponent } from './hex-grid.component';
import { LocationDetailComponent } from './location-detail/location-detail.component';
import { HexDirectionDialogComponent } from './hex-direction-dialog/hex-direction-dialog.component';
import { GridSizeDialogComponent } from './grid-size-dialog.component';
import { CampaignMapManagerComponent } from './campaign-map-manager/campaign-map-manager.component';
import { HexMapTextImportComponent } from './hex-map-text-import/hex-map-text-import.component';
import { WorldGeneratorDialogComponent } from './world-generator-dialog/world-generator-dialog.component';
import { HexLocationEditorDialogComponent } from './hex-location-editor-dialog/hex-location-editor-dialog.component';

// Material imports
import { MatDialogModule } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatSnackBarModule } from '@angular/material/snack-bar';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatExpansionModule } from '@angular/material/expansion';
import { MatChipsModule } from '@angular/material/chips';
import { MatListModule } from '@angular/material/list';
import { MatTooltipModule } from '@angular/material/tooltip';
import { MatSelectModule } from '@angular/material/select';
import { MatSliderModule } from '@angular/material/slider';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatRadioModule } from '@angular/material/radio';

@NgModule({
    declarations: [
        HexGridComponent,
        CampaignMapManagerComponent,
        HexMapTextImportComponent,
        WorldGeneratorDialogComponent
    ],
    imports: [
        CommonModule,
        FormsModule,
        ReactiveFormsModule,
        // Material modules
        MatDialogModule,
        MatButtonModule,
        MatFormFieldModule,
        MatInputModule,
        MatCardModule,
        MatIconModule,
        MatSnackBarModule,
        MatProgressBarModule,
        MatButtonToggleModule,
        MatExpansionModule,
        MatChipsModule,
        MatListModule,
        MatTooltipModule,
        MatSelectModule,
        MatSliderModule,
        MatCheckboxModule,
        MatRadioModule,
        // Standalone components
        LocationDetailComponent,
        HexDirectionDialogComponent,
        GridSizeDialogComponent,
        HexLocationEditorDialogComponent
    ],
    exports: [
        HexGridComponent,
        CampaignMapManagerComponent,
        HexMapTextImportComponent,
        WorldGeneratorDialogComponent,
        LocationDetailComponent,
        HexDirectionDialogComponent,
        GridSizeDialogComponent,
        HexLocationEditorDialogComponent
    ]
})
export class HexGridModule { }
