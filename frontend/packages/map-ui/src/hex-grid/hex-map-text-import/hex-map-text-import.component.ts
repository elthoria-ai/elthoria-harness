import { Component, Inject } from '@angular/core';
import { MatDialogRef, MAT_DIALOG_DATA } from '@angular/material/dialog';
import { BrowserDocumentService } from '../../services/browser-document.service';
import { HexGridService } from '../hex-grid.service';

export interface HexMapTextImportData {
  existingText?: string;
}

export interface GrammarInfo {
  terrainCodes: { [key: string]: string };
  coordinateSystems: string[];
  sections: string[];
}

@Component({
  selector: 'app-hex-map-text-import',
  templateUrl: './hex-map-text-import.component.html',
  styleUrls: ['./hex-map-text-import.component.scss']
})
export class HexMapTextImportComponent {
  mapText: string = '';
  parsing: boolean = false;
  parseError: string | null = null;
  validationErrors: string[] = [];
  parsedData: any = null;
  showGrammarHelp: boolean = false;
  grammarInfo: GrammarInfo | null = null;

  constructor(
    public dialogRef: MatDialogRef<HexMapTextImportComponent>,
    @Inject(MAT_DIALOG_DATA) public data: HexMapTextImportData,
    private hexGridService: HexGridService,
    private browserDocument: BrowserDocumentService
  ) {
    if (data?.existingText) {
      this.mapText = data.existingText;
    } else {
      this.loadTemplate();
    }
    this.loadGrammarInfo();
  }

  loadTemplate(): void {
    const template = `## HEADER
Title: "New Hex Campaign Map"
Created: ${new Date().toISOString()}
Campaign: "My Campaign"
Scale: 6 miles per hex
Season: spring
Date: "Day 1"

## MAP_DEFINITION
coordinate_system=offset-odd-r
width=10
height=10

## HEX_GRID
??????????
??????????
??????????
??????????
??????????
??????????
??????????
??????????
??????????
??????????

## LOCATIONS
loc1: 5,5 name="Starting Town" type=village description="A small village" population=500

## POINTS_OF_INTEREST

## CONNECTIONS

## BLOCKERS

## EVENTS

## ENCOUNTERS

## REGIONS

## FACTIONS
`;
    this.mapText = template;
  }

  loadGrammarInfo(): void {
    this.hexGridService.getGrammarInfo().subscribe(
      info => {
        this.grammarInfo = info as GrammarInfo;
      },
      error => console.error('Failed to load grammar info', error)
    );
  }

  parseMap(): void {
    if (!this.mapText || this.mapText.trim().length === 0) {
      this.parseError = 'Please enter hex map text';
      return;
    }

    this.parsing = true;
    this.parseError = null;
    this.validationErrors = [];
    this.parsedData = null;

    this.hexGridService.parseAndValidateCampaignMap(this.mapText).subscribe(
      response => {
        this.parsing = false;
        if (response.success) {
          this.parsedData = response.data;
          this.validationErrors = response.validationErrors || [];
          
          if (this.validationErrors.length === 0) {
            // Auto-close and return data if no errors
            setTimeout(() => {
              this.onImport();
            }, 500);
          }
        } else {
          this.parseError = response.error || 'Parse failed';
        }
      },
      error => {
        this.parsing = false;
        this.parseError = error.error?.error || error.message || 'Failed to parse map';
      }
    );
  }

  onImport(): void {
    if (this.parsedData) {
      this.dialogRef.close(this.parsedData);
    }
  }

  onCancel(): void {
    this.dialogRef.close();
  }

  toggleGrammarHelp(): void {
    this.showGrammarHelp = !this.showGrammarHelp;
  }

  getTerrainCodesArray(): Array<{key: string, value: string}> {
    if (!this.grammarInfo?.terrainCodes) {
      return [];
    }
    return Object.entries(this.grammarInfo.terrainCodes).map(([key, value]) => ({ key, value }));
  }

  insertTerrainCode(code: string): void {
    // Insert terrain code at cursor position
    const textarea = this.browserDocument.querySelector<HTMLTextAreaElement>('textarea');
    if (textarea) {
      const start = textarea.selectionStart;
      const end = textarea.selectionEnd;
      const text = this.mapText;
      this.mapText = text.substring(0, start) + code + text.substring(end);
      
      // Reset cursor position
      setTimeout(() => {
        textarea.focus();
        textarea.setSelectionRange(start + code.length, start + code.length);
      }, 0);
    }
  }

  loadExample(): void {
    const example = `## HEADER
Title: "Wilderness Region - Eastern Frontier"
Created: ${new Date().toISOString()}
Campaign: "Forgotten Realms Campaign"
Scale: 6 miles per hex
Season: summer
Date: "Mirtul 15, 1492 DR"

## MAP_DEFINITION
coordinate_system=offset-odd-r
width=8
height=8

## HEX_GRID
FFFFFFFF
FFMHHHFF
FMMMHHFF
FMMHHPPF
FHHPPPPP
FPPPPPCV
PPPPPCCC
PPPPPPPP

## LOCATIONS
greenwood: 1,1 name="Greenwood Village" type=village description="A peaceful logging community" population=250 services=["inn","blacksmith","general_store"]
ironpeak: 2,2 name="Ironpeak Fortress" type=fortress description="Ancient dwarven fortress" population=500 danger_level=3
mistyvale: 5,5 name="Misty Vale" type=city description="Major trading city" population=5000 services=["temple","wizard_tower","market","inn","blacksmith"]

## POINTS_OF_INTEREST
ancient_shrine: name="Shrine of the Old Gods" poi_type=structure-shrine coordinate=3,4 description="A weathered stone shrine" danger_rating=2 interactable=true
hidden_cave: name="Hidden Cave Entrance" poi_type=natural-cave coordinate=2,3 description="A narrow cave opening" discovery_dc=15 danger_rating=4

## CONNECTIONS
road1: from=1,1 to=5,5 type=road travel_time=2 days difficulty=easy
mountain_pass: from=2,2 to=3,3 type=mountain_pass travel_time=1 days difficulty=hard condition="Requires climbing gear"

## BLOCKERS
cliff_wall: name="Cliff Face" blocker_type=cliff hexes=[2,1,2,2] directions=[north] severity=extreme bypass_methods=["Climbing DC 20","Fly spell"]

## EVENTS
harvest_fest: name="Harvest Festival" event_type=festival hexes=[5,5] trigger=time-based scheduled_time="Mirtul 20" duration="3 days" description="Annual harvest celebration"

## ENCOUNTERS
forest_enc: hexes=[0,0,1,0,0,1,1,1] encounters=["1d4 wolves","1d2 brown bears","Bandit patrol"]
mountain_enc: hexes=[2,2,3,2,2,3,3,3] encounters=["1d2 giant eagles","Orc scouts","Rockslide hazard"]

## WEATHER
summer_heat: name="Summer Heat" weather_type=heat-wave hexes=[0,0,7,7] season=[summer] intensity=5 travel_impact="Extra water consumption"

## RESOURCES
iron_deposit: name="Iron Deposits" resource_type=mineral-iron hexes=[2,2,3,2] abundance=rich quality=good harvest_dc=15 base_value="50gp per unit"
timber: name="Quality Timber" resource_type=lumber-common hexes=[0,0,1,1] abundance=abundant quality=excellent renewable=true seasonal=[spring,summer,autumn]

## REGIONS
greenwood_forest: name="Greenwood Forest" hexes=[0,0,1,0,0,1,1,1] terrain_type=forest climate="Temperate" danger_level=2 description="Dense forest with ancient trees"
iron_mountains: name="Iron Mountains" hexes=[2,2,3,2,2,3,3,3] terrain_type=mountain climate="Cold" danger_level=4 description="Treacherous mountain range"
trading_plains: name="Trading Plains" hexes=[4,4,5,5,6,6,7,7] terrain_type=plains climate="Temperate" danger_level=1 description="Fertile farmland and trade routes"

## FACTIONS
rangers_guild: name="Rangers of Greenwood" description="Protectors of the forest" territory=[0,0,1,0,0,1,1,1] alignment=neutral_good influence=7
merchants_consortium: name="Merchants' Consortium" description="Trading alliance" territory=[5,5,6,6] alignment=neutral influence=8 relationships=[rangers_guild:"friendly"]
`;
    this.mapText = example;
  }

  clearText(): void {
    if (confirm('Clear all text and start fresh?')) {
      this.loadTemplate();
      this.parsedData = null;
      this.parseError = null;
      this.validationErrors = [];
    }
  }
}
