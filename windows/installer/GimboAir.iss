; Gimbo Air - Setup (Inno Setup 6), abgeleitet vom Setup von Gimbo Audioman
; Gebaut im GitHub-Workflow nach "dotnet publish":
;   iscc /DAppVersion=0.1.0 /DSourceDir=..\..\publish windows\installer\GimboAir.iss
; Ergebnis: setup-out\Gimbo-Air-Setup.exe (der Workflow benennt sie mit Version um). Die AppId ist fest (Updates).
;
; Installiert für den angemeldeten Benutzer nach "%LOCALAPPDATA%\Programs\Gimbo Air", ohne Administratorrechte.
; Darum keine Firewall-Regel: Windows fragt beim ersten Start selbst, ob Gimbo Air ins private Netzwerk darf.

#ifndef AppVersion
  #define AppVersion "0.0.0"
#endif
#ifndef SourceDir
  #define SourceDir "..\..\publish"
#endif
#define AppName "Gimbo Air"
#define AppExe "Gimbo Air.exe"
#define RepoUrl "https://github.com/Hiarni/Gimbo-Air"
#if Pos("-", AppVersion) > 0
  #define NumVersion Copy(AppVersion, 1, Pos("-", AppVersion) - 1)
#else
  #define NumVersion AppVersion
#endif

[Setup]
AppId={{BD2D938E-61DB-44A1-9D2D-66B7B7E4F171}
AppName={#AppName}
AppVersion={#AppVersion}
AppVerName={#AppName} {#AppVersion}
AppPublisher=Hiarni
AppPublisherURL=https://github.com/Hiarni
AppSupportURL={#RepoUrl}/issues
AppUpdatesURL={#RepoUrl}/releases
AppCopyright=Copyright (c) 2026 Hiarni
VersionInfoVersion={#NumVersion}
VersionInfoProductVersion={#NumVersion}
VersionInfoProductTextVersion={#AppVersion}
VersionInfoProductName={#AppName}
VersionInfoDescription={#AppName} Setup
VersionInfoCompany=Hiarni
PrivilegesRequired=lowest
DefaultDirName={autopf}\{#AppName}
DisableProgramGroupPage=yes
DisableDirPage=auto
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
MinVersion=10.0.17763
WizardStyle=modern
WizardImageFile=installerWizard.bmp
WizardSmallImageFile=installerWizardSmall.bmp
SetupIconFile=..\GimboAir.App\Assets\GimboAir.ico
UninstallDisplayIcon={app}\{#AppExe}
UninstallDisplayName={#AppName}
LicenseFile=..\..\LICENSE
OutputDir=..\..\setup-out
OutputBaseFilename=Gimbo-Air-Setup
Compression=lzma2/max
SolidCompression=yes
; Läuft Gimbo Air noch, schließt Setup es über den Restart Manager
CloseApplications=force
RestartApplications=no
ShowLanguageDialog=auto
LanguageDetectionMethod=uilanguage

[Languages]
Name: "de"; MessagesFile: "compiler:Languages\German.isl"
Name: "en"; MessagesFile: "compiler:Default.isl"

[CustomMessages]
de.Autostart=Mit Windows starten (still im Infobereich)
en.Autostart=Start with Windows (quietly in the tray)

[Tasks]
; Ohne Autostart gleicht nichts ab, solange das Programm nicht läuft: darum vorausgewählt
Name: "autostart"; Description: "{cm:Autostart}"
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"; Flags: unchecked

[Files]
Source: "{#SourceDir}\{#AppExe}"; DestDir: "{app}"; Flags: ignoreversion
Source: "{#SourceDir}\LICENSE.txt"; DestDir: "{app}"; Flags: ignoreversion

[Icons]
Name: "{autoprograms}\{#AppName}"; Filename: "{app}\{#AppExe}"
Name: "{autodesktop}\{#AppName}"; Filename: "{app}\{#AppExe}"; Tasks: desktopicon

[Run]
Filename: "{app}\{#AppExe}"; Description: "{cm:LaunchProgram,{#AppName}}"; Flags: nowait postinstall skipifsilent

[Registry]
; Gleicher Eintrag wie „Mit Windows starten“ im Programm (Autostart.cs); beim Deinstallieren wird er entfernt
Root: HKCU; Subkey: "Software\Microsoft\Windows\CurrentVersion\Run"; ValueType: string; ValueName: "Gimbo Air"; ValueData: """{app}\{#AppExe}"" --tray"; Tasks: autostart
Root: HKCU; Subkey: "Software\Microsoft\Windows\CurrentVersion\Run"; ValueType: none; ValueName: "Gimbo Air"; Flags: uninsdeletevalue
