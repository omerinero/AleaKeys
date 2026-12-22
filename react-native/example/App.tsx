import { useRef, useState } from 'react';
import { Button, ScrollView, StatusBar, StyleSheet, Switch, Text, useColorScheme, View } from 'react-native';
import { SafeAreaProvider, SafeAreaView } from 'react-native-safe-area-context';
import { AleaPinIndicator, AleaSecureKeyboard } from 'aleakeys-react-native';
import type { AleaConfig, AleaEvent, AleaSecureKeyboardRef } from 'aleakeys-react-native';

const examples: Record<string, AleaConfig> = {
  PIN: { profile: 'pin', showReshuffleKey: true },
  Password: { profile: 'password', shuffle: 'onEachKeystroke' },
  Message: { profile: 'message', shuffle: 'onEachWord' },
  'Top bar': { profile: 'password', reshuffleKeyPosition: 'top' },
};

/** The PIN of this example is 1234. Never compare or show the input of a real app like this. */
const isExamplePin = (bytes: Uint8Array) => bytes.length === 4 && bytes.every((byte, i) => byte === 0x31 + i);

function Example() {
  const keyboard = useRef<AleaSecureKeyboardRef>(null);
  const [name, setName] = useState('PIN');
  const [isShown, setIsShown] = useState(true);
  const [blocksCapture, setBlocksCapture] = useState(true);
  const [length, setLength] = useState(0);
  const [isError, setIsError] = useState(false);
  const [result, setResult] = useState('');
  const [events, setEvents] = useState<string[]>([]);
  const isDark = useColorScheme() === 'dark';
  const text = { color: isDark ? 'white' : 'black' };
  const isPin = name === 'PIN';

  function open(example: string) {
    setName(example);
    setIsShown(true);
    setIsError(false);
    setResult('');
    setEvents([]);
  }

  function submit(bytes: Uint8Array) {
    const isCorrect = !isPin || isExamplePin(bytes);
    setResult(`${bytes.length} bytes, ${isCorrect ? 'accepted' : 'wrong PIN'}`);
    setIsError(!isCorrect);
    bytes.fill(0);
  }

  function handle(event: AleaEvent) {
    setEvents(previous => [
      ...previous.slice(-7),
      event.type === 'inputChanged' ? `${event.type} ${event.length}` : event.type,
    ]);
    if (event.type !== 'inputChanged') return;
    setLength(event.length);
    if (event.length > 0) setIsError(false);
  }

  return (
    <View style={[styles.screen, { backgroundColor: isDark ? 'black' : 'white' }]}>
      <StatusBar barStyle={isDark ? 'light-content' : 'dark-content'} />
      <SafeAreaView style={styles.screen} edges={['top', 'left', 'right']}>
        <ScrollView contentContainerStyle={styles.content}>
          <View style={styles.row}>
            {Object.keys(examples).map(example => (
              <Button key={example} title={example} onPress={() => open(example)} />
            ))}
          </View>
          <View style={styles.row}>
            <Button title="Reshuffle" onPress={() => keyboard.current?.reshuffle()} />
            <Button title={isShown ? 'Hide' : 'Show'} onPress={() => setIsShown(!isShown)} />
            <Text style={text}>Block capture</Text>
            <Switch value={blocksCapture} onValueChange={setBlocksCapture} accessibilityLabel="Block capture" />
          </View>
          {isPin && <AleaPinIndicator length={length} capacity={4} isError={isError} />}
          <Text style={text} testID="result">{result}</Text>
          <Text style={text} testID="events">{events.join(', ')}</Text>
        </ScrollView>
      </SafeAreaView>
      {isShown && (
        <AleaSecureKeyboard
          ref={keyboard}
          config={{ ...examples[name], blockScreenCapture: blocksCapture }}
          length={isPin ? { min: 4, max: 4 } : undefined}
          onSubmit={submit}
          onEvent={handle}
        />
      )}
    </View>
  );
}

export default function App() {
  return (
    <SafeAreaProvider>
      <Example />
    </SafeAreaProvider>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1 },
  content: { alignItems: 'center', gap: 16, padding: 16 },
  row: { flexDirection: 'row', flexWrap: 'wrap', alignItems: 'center', justifyContent: 'center', gap: 8 },
});
