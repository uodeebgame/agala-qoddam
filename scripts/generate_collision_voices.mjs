#!/usr/bin/env node
/**
 * Optional dev/build-time helper to batch-generate offline Egyptian Arabic collision voice clips
 * into app/src/main/assets/voices/voice_collision_1..6.wav using @google/genai when GEMINI_API_KEY is set.
 * At runtime, SoundEngine plays bundled assets first and falls back to Android TextToSpeech (ar-EG).
 */
import fs from "node:fs";
import path from "node:path";

const PHRASES = [
  "متحاسب يا أسطى!",
  "خد بالك وانت راجع ياعمّنا!",
  "على مهلك، الدنيا زحمة خلقة!",
  "إيه يا عم، شايفني شفاف ولا إيه؟!",
  "استنى أما السكة تفتح يا كابتن!",
  "واحدة واحدة، انت هتطير ولا إيه!"
];

const OUT_DIR = path.resolve(process.cwd(), "app/src/main/assets/voices");

function wrapPcm16ToWav(pcmBuffer, sampleRate = 24000) {
  const header = Buffer.alloc(44);
  const dataSize = pcmBuffer.length;
  header.write("RIFF", 0);
  header.writeUInt32LE(36 + dataSize, 4);
  header.write("WAVE", 8);
  header.write("fmt ", 12);
  header.writeUInt32LE(16, 16);
  header.writeUInt16LE(1, 20);
  header.writeUInt16LE(1, 22);
  header.writeUInt32LE(sampleRate, 24);
  header.writeUInt32LE(sampleRate * 2, 28);
  header.writeUInt16LE(2, 32);
  header.writeUInt16LE(16, 34);
  header.write("data", 36);
  header.writeUInt32LE(dataSize, 40);
  return Buffer.concat([header, pcmBuffer]);
}

async function main() {
  const apiKey = process.env.GEMINI_API_KEY;
  if (!apiKey) {
    console.log("GEMINI_API_KEY not set — skipping voice generation (Android ar-EG TTS fallback stays active).");
    return;
  }

  const { GoogleGenAI } = await import("@google/genai");
  const ai = new GoogleGenAI({ apiKey });
  fs.mkdirSync(OUT_DIR, { recursive: true });

  for (let i = 0; i < PHRASES.length; i++) {
    const phrase = PHRASES[i];
    const outPath = path.join(OUT_DIR, `voice_collision_${i + 1}.wav`);
    const response = await ai.models.generateContent({
      model: "gemini-2.5-flash-preview-tts",
      contents: `Speak in a short, dry, playful Egyptian Arabic (اللهجة المصرية) street-driver tone without background sound: ${phrase}`,
      config: {
        responseModalities: ["AUDIO"],
        speechConfig: {
          voiceConfig: {
            prebuiltVoiceConfig: { voiceName: "Charon" }
          }
        }
      }
    });

    const part = response?.candidates?.[0]?.content?.parts?.find((p) => p.inlineData?.data);
    if (!part?.inlineData?.data) {
      console.warn(`No audio returned for clip ${i + 1}`);
      continue;
    }
    const rawBuf = Buffer.from(part.inlineData.data, "base64");
    const mime = part.inlineData.mimeType || "";
    const finalBuf = mime.includes("wav") ? rawBuf : wrapPcm16ToWav(rawBuf, 24000);
    fs.writeFileSync(outPath, finalBuf);
    console.log(`Generated ${path.relative(process.cwd(), outPath)} (${finalBuf.length} bytes)`);
  }
}

main().catch((err) => {
  console.error("Failed generating collision voices:", err);
  process.exitCode = 1;
});
