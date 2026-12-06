[Setup]
AppId={{D1F5A0C3-0F5B-4E95-9A18-SURFING-APP}}
AppName=SURFING
AppVersion=1.0.0
AppPublisher=SURFING
DefaultDirName={localappdata}\SURFING
DefaultGroupName=SURFING
OutputDir=..\build\installer
OutputBaseFilename=SURFING-Setup-1.0.0
Compression=lzma
SolidCompression=yes
PrivilegesRequired=lowest
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
SetupIconFile=
DisableProgramGroupPage=yes

[Files]
Source: "..\build\package\app\*"; DestDir: "{app}\app"; Flags: recursesubdirs createallsubdirs
Source: "..\build\package\engine\*"; DestDir: "{app}\engine"; Flags: recursesubdirs createallsubdirs
Source: "..\packaging\Start-SURFING.ps1"; DestDir: "{app}\bin"; Flags: ignoreversion
Source: "..\packaging\Stop-SURFING.ps1"; DestDir: "{app}\bin"; Flags: ignoreversion

[Icons]
Name: "{group}\SURFING"; Filename: "powershell.exe"; Parameters: "-ExecutionPolicy Bypass -WindowStyle Hidden -File ""{app}\bin\Start-SURFING.ps1"""; WorkingDir: "{app}"
Name: "{group}\Stop SURFING"; Filename: "powershell.exe"; Parameters: "-ExecutionPolicy Bypass -File ""{app}\bin\Stop-SURFING.ps1"""; WorkingDir: "{app}"
Name: "{autodesktop}\SURFING"; Filename: "powershell.exe"; Parameters: "-ExecutionPolicy Bypass -WindowStyle Hidden -File ""{app}\bin\Start-SURFING.ps1"""; WorkingDir: "{app}"; Tasks: desktopicon

[Tasks]
Name: "desktopicon"; Description: "Create a &desktop icon"; GroupDescription: "Additional icons:"

[Run]
; Auto-launch disabled for silent install stability; launch via Start menu instead
; Filename: "powershell.exe"; Parameters: "-ExecutionPolicy Bypass -WindowStyle Hidden -File ""{app}\bin\Start-SURFING.ps1"""; Description: "Launch SURFING"; Flags: nowait postinstall skipifsilent

[UninstallRun]
Filename: "powershell.exe"; Parameters: "-ExecutionPolicy Bypass -File ""{app}\bin\Stop-SURFING.ps1"""; RunOnceId: "StopSurfing"; Flags: runhidden waituntilterminated

[Code]
var
  CleanDataCheck: TNewCheckBox;

procedure CurUninstallStepChanged(CurUninstallStep: TUninstallStep);
begin
  if CurUninstallStep = usUninstall then
  begin
    if CleanDataCheck.Checked then
    begin
      DelTree(ExpandConstant('{localappdata}\SURFING'), True, True, True);
    end;
  end;
end;

procedure InitializeUninstallProgressForm();
begin
  CleanDataCheck := TNewCheckBox.Create(WizardForm);
  CleanDataCheck.Parent := WizardForm.ProgressGauge.Parent;
  CleanDataCheck.Left := ScaleX(36);
  CleanDataCheck.Top := WizardForm.ProgressGauge.Top + ScaleY(60);
  CleanDataCheck.Width := ScaleX(300);
  CleanDataCheck.Height := ScaleY(17);
  CleanDataCheck.Caption := 'Delete SURFING user data (%LOCALAPPDATA%\SURFING)';
  CleanDataCheck.Checked := False;
end;
