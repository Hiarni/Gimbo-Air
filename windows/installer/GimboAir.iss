; Gimbo Air Setup (Inno Setup 6): iscc /DAppVersion=<Version> /DSourceDir=..\..\publish windows\installer\GimboAir.iss
; Je Benutzer ohne Adminrechte, darum keine Firewall-Regel (Windows fragt beim ersten Start). AppId nie ändern, sonst kein Update.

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
; Vorausgewählt: ohne laufendes Programm gleicht nichts ab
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
; Derselbe Eintrag wie „Mit Windows starten“ im Programm
Root: HKCU; Subkey: "Software\Microsoft\Windows\CurrentVersion\Run"; ValueType: string; ValueName: "Gimbo Air"; ValueData: """{app}\{#AppExe}"" --tray"; Tasks: autostart
Root: HKCU; Subkey: "Software\Microsoft\Windows\CurrentVersion\Run"; ValueType: none; ValueName: "Gimbo Air"; Flags: uninsdeletevalue

[UninstallDelete]
; Legt das Programm selbst an: Senden-an-Eintrag, die beim Update getauschte EXE und ein halber Update-Download
Type: files; Name: "{usersendto}\Gimbo Air.lnk"
Type: files; Name: "{app}\{#AppExe}.old"
Type: files; Name: "{app}\{#AppExe}.new"
Type: files; Name: "{app}\.gimbo-update-*"

[Code]
{ Laufende Prozesse, deren EXE in Dir liegt, als Argumente fuer taskkill; eine portable Kopie an anderem Ort zaehlt nicht (wie Gimbo Converter) }
function FindAppProcesses(const Dir: String): String;
var
  Locator, Service, Items, Item, Value: Variant;
  I, Pid: Integer;
  ProcPath: String;
begin
  Result := '';
  try
    Locator := CreateOleObject('WbemScripting.SWbemLocator');
    Service := Locator.ConnectServer('.', 'root\CIMV2');
    Items := Service.ExecQuery('SELECT ProcessId, ExecutablePath FROM Win32_Process WHERE Name = "{#AppExe}"');
    for I := 0 to Items.Count - 1 do
    begin
      Item := Items.ItemIndex(I);
      Value := Item.ExecutablePath;
      if (not VarIsNull(Value)) and (not VarIsEmpty(Value)) then
      begin
        ProcPath := Value;
        if CompareText(RemoveBackslashUnlessRoot(ExtractFileDir(ProcPath)), RemoveBackslashUnlessRoot(Dir)) = 0 then
        begin
          Pid := Item.ProcessId;
          Result := Result + ' /PID ' + IntToStr(Pid);
        end;
      end;
    end;
  except
    Result := '';
  end;
end;

{ Gimbo Air laeuft meist im Infobereich: vor dem Entfernen beenden, sonst bliebe die gesperrte EXE liegen und liefe weiter }
procedure CurUninstallStepChanged(CurUninstallStep: TUninstallStep);
var
  Code: Integer;
  Pids: String;
begin
  if CurUninstallStep <> usUninstall then
    Exit;
  Pids := FindAppProcesses(ExpandConstant('{app}'));
  if Pids <> '' then
  begin
    Exec(ExpandConstant('{sys}\taskkill.exe'), '/F' + Pids, '', SW_HIDE, ewWaitUntilTerminated, Code);
    Sleep(1500);
  end;
end;
