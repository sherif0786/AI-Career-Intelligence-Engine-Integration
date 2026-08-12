import os
from google import genai

def test_gemini():
    # Attempt to load environment variables from .env file
    try:
        from dotenv import load_dotenv
        load_dotenv()
    except ImportError:
        pass
        
    api_key = os.environ.get("GEMINI_API_KEY")
    if not api_key:
        print("[ERROR] GEMINI_API_KEY is NOT set in your environment or .env file.")
        print("ACTION: Create a '.env' file in this folder and add: GEMINI_API_KEY=your_key")
        print("Status: The system is currently running on the local Keyword Fallback Engine.")
        return
        
    masked_key = api_key[:6] + "..." + api_key[-4:] if len(api_key) > 10 else "configured"
    print(f"[KEY] GEMINI_API_KEY detected ({masked_key})")
    print("Testing connection to Google GenAI (gemini-2.0-flash)...")
    
    try:
        client = genai.Client()
        response = client.models.generate_content(
            model='gemini-2.0-flash',
            contents="Say 'Gemini API is fully operational and active!'"
        )
        print("[SUCCESS] CONNECTION SUCCESSFUL!")
        print(f"[RESPONSE] Gemini response: {response.text.strip()}")
    except Exception as e:
        print(f"[ERROR] API connection failed: {e}")
        print("ACTION: Check if your API key is valid and you have internet access.")

if __name__ == '__main__':
    test_gemini()
