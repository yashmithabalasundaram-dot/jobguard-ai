/** @type {import('tailwindcss').Config} */
export default {
  darkMode: 'class',
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      colors: {
        midnight: '#070D22',
        indigoDeep: '#151942',
        royalIndigo: '#231F5E',
        electricIndigo: '#4F46E5',
        luminousLavender: '#818CF8',
        emeraldGuard: '#10B981',
      },
    },
  },
  plugins: [],
}
