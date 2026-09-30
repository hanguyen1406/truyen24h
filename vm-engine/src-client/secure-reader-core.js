(function(global) {
  'use strict';

  // 1. Deterministic PRNG matching Backend Java implementation
  function createPrng(seed) {
    var s = (typeof seed === 'number' ? seed : 12345678) >>> 0;
    return {
      next: function() {
        s |= 0;
        s = (s + 0x6d2b79f5) | 0;
        var t = Math.imul(s ^ (s >>> 15), 1 | s);
        t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
        return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
      },
      nextInt: function(max) {
        return Math.floor(this.next() * max);
      }
    };
  }

  function generatePermutation(size, prng) {
    var perm = new Int32Array(size);
    for (var i = 0; i < size; i++) perm[i] = i;
    for (var i = size - 1; i > 0; i--) {
      var j = prng.nextInt(i + 1);
      var tmp = perm[i];
      perm[i] = perm[j];
      perm[j] = tmp;
    }
    return perm;
  }

  // 2. Standard RFC-6234 SHA-256 implementation inside VM bytecode
  function sha256(str) {
    var K = [
      0x428a2f98, 0x71374491, 0xb5c0fbcf, 0xe9b5dba5, 0x3956c25b, 0x59f111f1, 0x923f82a4, 0xab1c5ed5,
      0xd807aa98, 0x12835b01, 0x243185be, 0x550c7dc3, 0x72be5d74, 0x80deb1fe, 0x9bdc06a7, 0xc19bf174,
      0xe49b69c1, 0xefbe4786, 0x0fc19dc6, 0x240ca1cc, 0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
      0x983e5152, 0xa831c66d, 0xb00327c8, 0xbf597fc7, 0xc6e00bf3, 0xd5a79147, 0x06ca6351, 0x14292967,
      0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13, 0x650a7354, 0x766a0abb, 0x81c2c92e, 0x92722c85,
      0xa2bfe8a1, 0xa81a664b, 0xc24b8b70, 0xc76c51a3, 0xd192e819, 0xd6990624, 0xf40e3585, 0x106aa070,
      0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5, 0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3,
      0x748f82ee, 0x78a5636f, 0x84c87814, 0x8cc70208, 0x90befffa, 0xa4506ceb, 0xbef9a3f7, 0xc67178f2
    ];

    var H = [0x6a09e667, 0xbb67ae85, 0x3c6ef372, 0xa54ff53a, 0x510e527f, 0x9b05688c, 0x1f83d9ab, 0x5be0cd19];

    var bytes = [];
    for (var i = 0; i < str.length; i++) {
      var code = str.charCodeAt(i);
      if (code < 0x80) {
        bytes.push(code);
      } else if (code < 0x800) {
        bytes.push(0xc0 | (code >> 6), 0x80 | (code & 0x3f));
      } else if (code < 0xd800 || code >= 0xe000) {
        bytes.push(0xe0 | (code >> 12), 0x80 | ((code >> 6) & 0x3f), 0x80 | (code & 0x3f));
      } else {
        i++;
        code = 0x10000 + (((code & 0x3ff) << 10) | (str.charCodeAt(i) & 0x3ff));
        bytes.push(0xf0 | (code >> 18), 0x80 | ((code >> 12) & 0x3f), 0x80 | ((code >> 6) & 0x3f), 0x80 | (code & 0x3f));
      }
    }
    var len = bytes.length * 8;
    var words = [];
    for (var i = 0; i < bytes.length; i++) {
      words[i >> 2] |= bytes[i] << (24 - (i % 4) * 8);
    }
    words[len >> 5] |= 0x80 << (24 - (len % 32));
    words[(((len + 64) >> 9) << 4) + 15] = len;

    var W = new Array(64);
    for (var i = 0; i < words.length; i += 16) {
      var a = H[0], b = H[1], c = H[2], d = H[3], e = H[4], f = H[5], g = H[6], h = H[7];
      for (var t = 0; t < 64; t++) {
        if (t < 16) {
          W[t] = words[i + t] | 0;
        } else {
          var s0 = ((W[t - 15] >>> 7) | (W[t - 15] << 25)) ^ ((W[t - 15] >>> 18) | (W[t - 15] << 14)) ^ (W[t - 15] >>> 3);
          var s1 = ((W[t - 2] >>> 17) | (W[t - 2] << 15)) ^ ((W[t - 2] >>> 19) | (W[t - 2] << 13)) ^ (W[t - 2] >>> 10);
          W[t] = (W[t - 16] + s0 + W[t - 7] + s1) | 0;
        }
        var S1 = ((e >>> 6) | (e << 26)) ^ ((e >>> 11) | (e << 21)) ^ ((e >>> 25) | (e << 7));
        var ch = (e & f) ^ ((~e) & g);
        var temp1 = (h + S1 + ch + K[t] + W[t]) | 0;
        var S0 = ((a >>> 2) | (a << 30)) ^ ((a >>> 13) | (a << 19)) ^ ((a >>> 22) | (a << 10));
        var maj = (a & b) ^ (a & c) ^ (b & c);
        var temp2 = (S0 + maj) | 0;

        h = g;
        g = f;
        f = e;
        e = (d + temp1) | 0;
        d = c;
        c = b;
        b = a;
        a = (temp1 + temp2) | 0;
      }
      H[0] = (H[0] + a) | 0;
      H[1] = (H[1] + b) | 0;
      H[2] = (H[2] + c) | 0;
      H[3] = (H[3] + d) | 0;
      H[4] = (H[4] + e) | 0;
      H[5] = (H[5] + f) | 0;
      H[6] = (H[6] + g) | 0;
      H[7] = (H[7] + h) | 0;
    }

    var res = '';
    for (var i = 0; i < 8; i++) {
      var v = H[i];
      for (var j = 7; j >= 0; j--) {
        var nibble = (v >>> (j * 4)) & 0xf;
        res += nibble.toString(16);
      }
    }
    return res;
  }

  // 3. Browser Fingerprinting & Bot Detection
  function collectFingerprint() {
    var components = [];
    var botScore = 0;
    var flags = [];

    // Screen info
    if (typeof screen !== 'undefined') {
      components.push('scr:' + screen.width + 'x' + screen.height + 'x' + screen.colorDepth);
    }

    // Navigator traits
    if (typeof navigator !== 'undefined') {
      components.push('ua:' + (navigator.userAgent || ''));
      components.push('lang:' + (navigator.language || ''));
      components.push('cores:' + (navigator.hardwareConcurrency || 1));
      components.push('mem:' + (navigator.deviceMemory || 'na'));
      components.push('platform:' + (navigator.platform || ''));

      // Bot checks:
      if (navigator.webdriver) {
        botScore += 60;
        flags.push('webdriver_true');
      }
      if (!navigator.languages || navigator.languages.length === 0) {
        botScore += 20;
        flags.push('no_languages');
      }
      if (navigator.plugins && navigator.plugins.length === 0 && !/mobile|android|iphone/i.test(navigator.userAgent)) {
        botScore += 15;
        flags.push('zero_plugins');
      }
    }

    // Automation globals detection
    if (typeof window !== 'undefined') {
      if (window.__nightmare || window.callPhantom || window._phantom || window.__selenium_evaluate) {
        botScore += 90;
        flags.push('automation_globals');
      }
      if (window.document && window.document.__webdriver_evaluate) {
        botScore += 90;
        flags.push('doc_webdriver');
      }
      if (window.outerWidth === 0 && window.outerHeight === 0) {
        botScore += 40;
        flags.push('zero_window');
      }
    }

    // Canvas fingerprint
    try {
      if (typeof document !== 'undefined') {
        var canvas = document.createElement('canvas');
        canvas.width = 200;
        canvas.height = 50;
        var ctx = canvas.getContext('2d');
        if (ctx) {
          ctx.textBaseline = 'top';
          ctx.font = '14px Arial';
          ctx.fillStyle = '#f60';
          ctx.fillRect(10, 5, 60, 20);
          ctx.fillStyle = '#069';
          ctx.fillText('Truyen24h Security <canvas> 1.0', 12, 10);
          var dataUrl = canvas.toDataURL();
          components.push('canvas:' + sha256(dataUrl).substring(0, 16));
        }
      }
    } catch (e) {
      components.push('canvas_err');
    }

    // WebGL fingerprint
    try {
      if (typeof document !== 'undefined') {
        var glCanvas = document.createElement('canvas');
        var gl = glCanvas.getContext('webgl') || glCanvas.getContext('experimental-webgl');
        if (gl) {
          var debugInfo = gl.getExtension('WEBGL_debug_renderer_info');
          if (debugInfo) {
            var vendor = gl.getParameter(debugInfo.UNMASKED_VENDOR_WEBGL) || '';
            var renderer = gl.getParameter(debugInfo.UNMASKED_RENDERER_WEBGL) || '';
            components.push('gl:' + vendor + '|' + renderer);
            if (/swiftshader|llvmpipe|virtualbox/i.test(renderer)) {
              botScore += 30;
              flags.push('headless_gl_renderer');
            }
          }
        }
      }
    } catch (e) {
      components.push('gl_err');
    }

    // Timezone
    try {
      components.push('tz:' + Intl.DateTimeFormat().resolvedOptions().timeZone);
    } catch (e) {
      components.push('tz_err');
    }

    var rawString = components.join(';');
    var fpHash = sha256(rawString);

    return {
      fingerprint: fpHash,
      botScore: botScore,
      flags: flags,
      rawSummary: rawString.substring(0, 100)
    };
  }

  // 4. Request Signer for Reader APIs
  var SECRET_SALT = 'truyen24h_vm_matrix_security_salt_2026';

  function signReaderRequest(chapterId, timestamp, nonce, fpInfo) {
    if (!fpInfo) {
      fpInfo = collectFingerprint();
    }
    var payload = [
      fpInfo.fingerprint,
      timestamp,
      chapterId,
      nonce,
      fpInfo.botScore,
      SECRET_SALT
    ].join(':');

    var signature = sha256(payload);

    return {
      signature: signature,
      fingerprint: fpInfo.fingerprint,
      timestamp: timestamp,
      nonce: nonce,
      botScore: fpInfo.botScore,
      flags: fpInfo.flags
    };
  }

  // 5. 2D Permutation Matrix Decryptor matching Backend
  // Decrypts directly into an HTML5 Canvas element
  function decryptToCanvas(targetCanvas, scrambledImgOrData, origHeight, origWidth, seed) {
    var N = origWidth;   // Scrambled height = original width
    var M = origHeight;  // Scrambled width = original height

    var prng = createPrng(seed);
    var pRow = generatePermutation(M, prng);
    var pCol = generatePermutation(M, prng);

    // Extract scrambled pixel buffer
    var scrambledData;
    var ctx = targetCanvas.getContext('2d');

    if (scrambledImgOrData instanceof ImageData) {
      scrambledData = scrambledImgOrData.data;
    } else {
      // It is an HTMLImageElement
      var offscreen = document.createElement('canvas');
      offscreen.width = M; // Scrambled cols
      offscreen.height = N; // Scrambled rows
      var offCtx = offscreen.getContext('2d');
      offCtx.drawImage(scrambledImgOrData, 0, 0);
      var imgData = offCtx.getImageData(0, 0, M, N);
      scrambledData = imgData.data;
    }

    // Convert to 32-bit pixel array for high performance
    var C = new Uint32Array(scrambledData.buffer);

    // Step 1': Invert Column Permutation A2 = C * P_col^T
    // In encryption: C[i][j] = A2[i][pCol[j]]
    // Therefore: A2[i][pCol[j]] = C[i][j]
    var A2 = new Uint32Array(N * M);
    for (var i = 0; i < N; i++) {
      var rowOffset = i * M;
      for (var j = 0; j < M; j++) {
        var origCol = pCol[j];
        A2[rowOffset + origCol] = C[rowOffset + j];
      }
    }

    // Step 2': Invert Transpose A1 = A2^T
    // In encryption: A2[j][i] = A1[i][j]
    // Therefore: A1[i][j] = A2[j][i]
    var A1 = new Uint32Array(M * N);
    for (var j = 0; j < N; j++) {
      for (var i = 0; i < M; i++) {
        A1[i * N + j] = A2[j * M + i];
      }
    }

    // Step 3': Invert Row Permutation A = P_row^T * A1
    // In encryption: A1[i][j] = A[pRow[i]][j]
    // Therefore: A[pRow[i]][j] = A1[i][j]
    var A = new Uint32Array(M * N);
    for (var i = 0; i < M; i++) {
      var origRow = pRow[i];
      var destOffset = origRow * N;
      var srcOffset = i * N;
      for (var j = 0; j < N; j++) {
        A[destOffset + j] = A1[srcOffset + j];
      }
    }

    // Resize target canvas to original dimensions
    targetCanvas.width = N;
    targetCanvas.height = M;

    // Render original image into target canvas
    var outputImgData = ctx.createImageData(N, M);
    var outputBuf = new Uint32Array(outputImgData.data.buffer);
    outputBuf.set(A);
    ctx.putImageData(outputImgData, 0, 0);

    return true;
  }

  // 6. Anti-debugging trap inside VM execution
  function antiDebugCheck() {
    var t0 = Date.now();
    for (var i = 0; i < 200000; i++) {
      var _dummy = (i * 3) ^ 0x5a;
    }
    var t1 = Date.now();
    if (t1 - t0 > 100) {
      throw new Error('Debugger detected');
    }
  }

  // Export to global scope
  var SecurityAPI = {
    version: '2.4.0',
    getFingerprint: collectFingerprint,
    signRequest: signReaderRequest,
    decryptToCanvas: decryptToCanvas,
    checkDebug: antiDebugCheck
  };

  try {
    globalThis.__TRUYEN24H_VM_CORE__ = SecurityAPI;
  } catch (e) {}

  if (typeof window !== 'undefined') {
    window.__TRUYEN24H_VM_CORE__ = SecurityAPI;
  }
  if (typeof global !== 'undefined') {
    global.__TRUYEN24H_VM_CORE__ = SecurityAPI;
  }

})(typeof window !== 'undefined' ? window : globalThis);
