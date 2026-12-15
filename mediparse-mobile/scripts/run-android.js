const { execFileSync, spawn } = require('node:child_process');
const fs = require('node:fs');
const path = require('node:path');

const projectDir = path.resolve(__dirname, '..');
const extraArgs = process.argv.slice(2);

function getShortProjectRoot(dir) {
  if (process.platform !== 'win32' || dir.length <= 40) {
    return dir;
  }

  // Reuse existing subst mapping if one already points to projectDir
  try {
    const substOutput = execFileSync('subst', [], { encoding: 'utf8' });
    for (const line of substOutput.split(/\r?\n/)) {
      const match = line.match(/^([A-Z]:)\\:\s*=>\s*(.+)$/i);
      if (match && path.resolve(match[2].trim()).toLowerCase() === dir.toLowerCase()) {
        return `${match[1]}\\`;
      }
    }
  } catch {
    // Ignore subst query errors and try mapping a free drive letter
  }

  const candidateDrives = ['M', 'N', 'P', 'Q', 'R', 'S', 'T', 'U', 'V', 'W', 'X', 'Y', 'Z'];
  for (const letter of candidateDrives) {
    const driveRoot = `${letter}:\\`;
    if (!fs.existsSync(driveRoot)) {
      execFileSync('subst', [`${letter}:`, dir], { stdio: 'inherit' });
      return driveRoot;
    }
  }

  return dir;
}

function setupAdbReverse() {
  try {
    const devicesOutput = execFileSync('adb', ['devices'], { encoding: 'utf8' });
    const hasDevice = devicesOutput
      .split(/\r?\n/)
      .some((line) => /\tdevice\s*$/.test(line));
    if (!hasDevice) {
      return;
    }
    execFileSync('adb', ['reverse', 'tcp:8080', 'tcp:8080'], { stdio: 'ignore' });
    execFileSync('adb', ['reverse', 'tcp:8081', 'tcp:8081'], { stdio: 'ignore' });
  } catch {
    // Non-fatal if adb is not in PATH or no device is ready yet
  }
}

const workDir = getShortProjectRoot(projectDir);
setupAdbReverse();

const child = spawn(
  process.platform === 'win32' ? 'npx.cmd' : 'npx',
  ['expo', 'run:android', ...extraArgs],
  {
    cwd: workDir,
    stdio: 'inherit',
    shell: process.platform === 'win32',
  }
);

child.on('exit', (code) => {
  process.exit(code ?? 1);
});
