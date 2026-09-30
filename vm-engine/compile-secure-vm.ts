import * as fs from 'fs';
import * as path from 'path';
import { ObfuscateSource } from './src/core';

async function main() {
  console.log('--- [Truyen24h] Compiling Secure Reader Core to VM Bytecode ---');
  const inputPath = path.join(__dirname, 'src-client', 'secure-reader-core.js');
  const outDir = path.join(__dirname, 'dist');
  const outputPath = path.join(outDir, 'secure-reader-vm.js');

  if (!fs.existsSync(outDir)) {
    fs.mkdirSync(outDir, { recursive: true });
  }

  const source = fs.readFileSync(inputPath, 'utf8');
  console.log(`Original Source Size: ${source.length} bytes`);

  const result = ObfuscateSource(source, {
    mangleIdentifiers: true,
    xorEncryptBytecode: true,
    minifyOutput: true,
    injectJunkExpressions: false,
    debugMode: false
  });

  fs.writeFileSync(outputPath, result.code, 'utf8');
  console.log(`[OK] Compiled into VM Bytecode: ${outputPath}`);
  console.log(`Bytecode Size: ${result.stats.bytecodeSize} bytes, Total VM Bundle Size: ${result.code.length} bytes`);
}

main().catch(err => {
  console.error('Compilation failed:', err);
  process.exit(1);
});
