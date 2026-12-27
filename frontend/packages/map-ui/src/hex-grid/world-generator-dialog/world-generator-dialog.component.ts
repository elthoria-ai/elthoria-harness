import { Component, OnInit } from '@angular/core';
import { MatDialogRef } from '@angular/material/dialog';
import { HexGridService, WorldGenerationConfig, GenerationOptions } from '../hex-grid.service';

@Component({
  selector: 'app-world-generator-dialog',
  templateUrl: './world-generator-dialog.component.html',
  styleUrls: ['./world-generator-dialog.component.scss']
})
export class WorldGeneratorDialogComponent implements OnInit {
  config: WorldGenerationConfig = {
    width: 30,
    height: 20,
    hexScale: 6,
    seed: Date.now(),
    worldTitle: 'My Fantasy World',
    campaignName: 'Epic Campaign',
    coordinateSystem: 'offset-odd-r',
    theme: 'BALANCED',
    civilizationDensity: 'MODERATE',
    magicLevel: 'MEDIUM',
    dangerLevel: 'MODERATE',
    terrainRoughness: 0.5,
    moistureLevel: 0.5,
    temperatureVariation: 0.5,
    minCities: 2,
    maxCities: 6,
    minVillages: 5,
    maxVillages: 15,
    minFactions: 2,
    maxFactions: 5,
    poiDensity: 0.15,
    ruinDensity: 0.05,
    dungeonDensity: 0.03,
    currentSeason: 'spring',
    currentDate: 'Year 1, Day 1'
  };

  options: GenerationOptions = {};
  generating = false;
  advanced = false;

  constructor(
    public dialogRef: MatDialogRef<WorldGeneratorDialogComponent>,
    private hexGridService: HexGridService
  ) {}

  ngOnInit(): void {
    // Load generation options from server
    this.hexGridService.getGenerationOptions().subscribe(
      options => {
        this.options = options;
        if (options.defaults) {
          // Apply defaults but keep user-modified values
          Object.keys(options.defaults).forEach(key => {
            if (this.config[key as keyof WorldGenerationConfig] === undefined) {
              (this.config as any)[key] = options.defaults[key];
            }
          });
        }
      },
      error => {
        console.error('Failed to load generation options:', error);
        // Set default options if server call fails
        this.options = {
          themes: [
            { value: 'BALANCED', label: 'Balanced' },
            { value: 'PEACEFUL', label: 'Peaceful' },
            { value: 'WAR_TORN', label: 'War Torn' },
            { value: 'EXPLORATION', label: 'Exploration' },
            { value: 'POST_APOCALYPTIC', label: 'Post Apocalyptic' },
            { value: 'MYTHIC', label: 'Mythic' }
          ],
          civilizationDensities: [
            { value: 'SPARSE', label: 'Sparse', multiplier: 0.5 },
            { value: 'MODERATE', label: 'Moderate', multiplier: 1.0 },
            { value: 'DENSE', label: 'Dense', multiplier: 2.0 }
          ],
          magicLevels: [
            { value: 'NONE', label: 'None', multiplier: 0.0 },
            { value: 'LOW', label: 'Low', multiplier: 0.5 },
            { value: 'MEDIUM', label: 'Medium', multiplier: 1.0 },
            { value: 'HIGH', label: 'High', multiplier: 1.5 },
            { value: 'VERY_HIGH', label: 'Very High', multiplier: 2.0 }
          ],
          dangerLevels: [
            { value: 'SAFE', label: 'Safe', multiplier: 0.5 },
            { value: 'MODERATE', label: 'Moderate', multiplier: 1.0 },
            { value: 'DANGEROUS', label: 'Dangerous', multiplier: 1.5 },
            { value: 'DEADLY', label: 'Deadly', multiplier: 2.0 }
          ]
        };
      }
    );
  }

  randomizeSeed(): void {
    this.config.seed = Date.now();
  }

  generateWorld(): void {
    this.generating = true;
    this.hexGridService.generateWorld(this.config).subscribe(
      response => {
        this.generating = false;
        if (response.success && response.worldData) {
          console.log('World generated successfully:', response.worldData);
          this.dialogRef.close(response.worldData);
        } else {
          alert(`Failed to generate world: ${response.error}`);
        }
      },
      error => {
        this.generating = false;
        console.error('World generation error:', error);
        alert(`Error generating world: ${error.error?.error || error.message || 'Unknown error'}`);
      }
    );
  }

  generateDefaultWorld(): void {
    this.generating = true;
    this.hexGridService.generateDefaultWorld(this.config.seed).subscribe(
      response => {
        this.generating = false;
        if (response.success && response.worldData) {
          console.log('Default world generated successfully:', response.worldData);
          this.dialogRef.close(response.worldData);
        } else {
          alert(`Failed to generate world: ${response.error}`);
        }
      },
      error => {
        this.generating = false;
        console.error('World generation error:', error);
        alert(`Error generating world: ${error.error?.error || error.message || 'Unknown error'}`);
      }
    );
  }

  cancel(): void {
    this.dialogRef.close();
  }

  toggleAdvanced(): void {
    this.advanced = !this.advanced;
  }
}
